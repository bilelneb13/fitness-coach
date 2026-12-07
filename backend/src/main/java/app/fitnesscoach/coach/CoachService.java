package app.fitnesscoach.coach;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.food.FoodProfileService;
import app.fitnesscoach.food.nutrition.TargetCalculator;
import app.fitnesscoach.food.plan.Portion;
import app.fitnesscoach.food.plan.PortionRepository;
import app.fitnesscoach.food.rules.FoodProfile;
import app.fitnesscoach.food.rules.FoodProfileRepository;
import app.fitnesscoach.life.LifeEventKind;
import app.fitnesscoach.life.LifeEventService;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.member.MemberRepository;
import app.fitnesscoach.member.Sex;
import app.fitnesscoach.progress.GoalPace;
import app.fitnesscoach.progress.MeasurementTrend;
import app.fitnesscoach.progress.ProgressData;
import app.fitnesscoach.progress.ProgressService;
import app.fitnesscoach.progress.SleepSummary;
import app.fitnesscoach.progress.StrengthTrend;
import app.fitnesscoach.progress.WeightTrend;
import app.fitnesscoach.checkin.DailyCheckin;
import app.fitnesscoach.checkin.DailyCheckinRepository;
import app.fitnesscoach.training.program.ProgramService;
import app.fitnesscoach.training.session.DatedSet;
import app.fitnesscoach.training.session.WorkoutSession;
import app.fitnesscoach.training.session.WorkoutSessionRepository;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The Sunday check-in: the week's numbers, the coach's proposals and its note. Private to its owner. On Sunday
 * it reviews the current week; on other days, the last full week (Monday to Sunday).
 */
@Service
public class CoachService {

    static final Duration RECENT_KCAL_CHANGE = Duration.ofDays(14);

    private final MemberRepository members;
    private final ProgressData data;
    private final FoodProfileRepository foodProfiles;
    private final FoodProfileService foodProfileService;
    private final PortionRepository portions;
    private final WorkoutSessionRepository sessions;
    private final DailyCheckinRepository checkins;
    private final ProgramService programs;
    private final CoachProposalRepository proposals;
    private final WeeklyNoteRepository notes;
    private final CoachNoteWriter noteWriter;
    private final LifeEventService lifeEvents;

    public CoachService(MemberRepository members, ProgressData data, FoodProfileRepository foodProfiles,
                        FoodProfileService foodProfileService, PortionRepository portions,
                        WorkoutSessionRepository sessions, DailyCheckinRepository checkins, ProgramService programs,
                        CoachProposalRepository proposals, WeeklyNoteRepository notes, CoachNoteWriter noteWriter,
                        LifeEventService lifeEvents) {
        this.members = members;
        this.data = data;
        this.foodProfiles = foodProfiles;
        this.foodProfileService = foodProfileService;
        this.portions = portions;
        this.sessions = sessions;
        this.checkins = checkins;
        this.programs = programs;
        this.proposals = proposals;
        this.notes = notes;
        this.noteWriter = noteWriter;
        this.lifeEvents = lifeEvents;
    }

    // ---- views ----

    public record WeightLine(BigDecimal trendKg, BigDecimal weeklyChangeKg, BigDecimal weeklyChangePct, int weighIns,
                             GoalPace.Band band) {
    }

    public record LiftLine(String name, StrengthTrend.Direction direction, BigDecimal change4wPct,
                           BigDecimal recentBestKg, boolean backToReference) {
    }

    public record SleepLine(BigDecimal avgHours, BigDecimal avgQuality, int poorNights, int nightsLogged) {
    }

    public record Adherence(int sessionsDone, Integer sessionsPlanned, int mobilityDone, int cardioDone,
                            int cardioPlanned, int mealsOnPlan, int mealsPlanned, int creatineDays,
                            boolean takesCreatine, Integer avgSteps, int stepTarget) {
    }

    public record WeekStats(WeightLine weight, BigDecimal waistCm, BigDecimal waistChange4wCm,
                            BigDecimal hipsChange4wCm, List<LiftLine> lifts, SleepLine sleep, Adherence adherence) {
    }

    public record ProposalView(UUID id, ProposalKind kind, String title, String rationale, ProposalStatus status) {
        static ProposalView of(CoachProposal p) {
            return new ProposalView(p.getId(), p.getKind(), p.getTitle(), p.getRationale(), p.getStatus());
        }
    }

    public record NoteView(String message, boolean byAi) {
    }

    public record CheckinView(LocalDate weekStart, LocalDate weekEnd, String goal, long weeksOnGoal,
                              WeeklyReview.Verdict verdict, String headline, WeekStats stats, List<String> notes,
                              List<ProposalView> proposals, NoteView note) {
    }

    public record Decision(ProposalView proposal, String message) {
    }

    /** What the Today tab needs: is there a check-in to look at, and anything to decide. */
    public record Summary(LocalDate weekStart, long pendingProposals, boolean noteWritten) {
    }

    // ---- check-in ----

    public static LocalDate weekStart(LocalDate today) {
        LocalDate monday = today.with(DayOfWeek.MONDAY);
        return today.getDayOfWeek() == DayOfWeek.SUNDAY ? monday : monday.minusWeeks(1);
    }

    /** Builds the check-in and brings its proposals up to date (adds new ones, drops ones that no longer apply). */
    @Transactional
    public CheckinView checkin(UUID memberId) {
        Member me = member(memberId);
        Week week = week(me);
        syncProposals(me, week);
        return view(me, week);
    }

    @Transactional(readOnly = true)
    public Summary summary(UUID memberId) {
        Member me = member(memberId);
        LocalDate start = weekStart(me.localToday());
        return new Summary(start, proposals.countByMemberIdAndStatus(me.getId(), ProposalStatus.PENDING),
                notes.findByMemberIdAndWeekStart(me.getId(), start).isPresent());
    }

    /** The coach's note for the week, written on first ask and kept. */
    @Transactional
    public NoteView note(UUID memberId) {
        Member me = member(memberId);
        Week week = week(me);
        var existing = notes.findByMemberIdAndWeekStart(me.getId(), week.start());
        if (existing.isPresent()) {
            return new NoteView(existing.get().getMessage(), existing.get().isByAi());
        }
        syncProposals(me, week);
        List<CoachProposal> pending = proposals.findByMemberIdAndWeekStartOrderByCreatedAt(me.getId(), week.start())
                .stream().filter(p -> p.getStatus() == ProposalStatus.PENDING).toList();
        CoachNoteWriter.Note note = noteWriter.write(me, week.start(), week.result(), week.stats(), pending);
        notes.save(new WeeklyNote(me.getId(), week.start(), note.message(), note.byAi()));
        return new NoteView(note.message(), note.byAi());
    }

    // ---- decisions ----

    @Transactional
    public Decision accept(UUID memberId, UUID proposalId) {
        Member me = member(memberId);
        CoachProposal p = owned(me, proposalId);
        if (p.getStatus() != ProposalStatus.PENDING) {
            throw new BadRequestException("This proposal was already decided or has expired");
        }
        String message = switch (p.getKind()) {
            case KCAL_CHANGE -> changeCalories(me, p.getKcalDelta());
            case SWITCH_GOAL -> switchGoal(me, p);
        };
        p.decide(ProposalStatus.ACCEPTED);
        return new Decision(ProposalView.of(p), message);
    }

    @Transactional
    public Decision reject(UUID memberId, UUID proposalId) {
        Member me = member(memberId);
        CoachProposal p = owned(me, proposalId);
        if (p.getStatus() == ProposalStatus.PENDING) {
            p.decide(ProposalStatus.REJECTED);
        }
        return new Decision(ProposalView.of(p), null);
    }

    /**
     * Moves the daily calorie target, never below the safety floor. Protein stays; carbs take the change, and fat
     * only if carbs would go below zero.
     */
    static int[] adjustTargets(int kcal, int protein, int carbs, int fat, int delta, int floor) {
        int newKcal = Math.max(floor, kcal + delta);
        int applied = newKcal - kcal;
        int newCarbs = carbs + Math.round(applied / 4f);
        int newFat = fat;
        if (newCarbs < 0) {
            newFat = Math.max(0, fat + Math.round(newCarbs * 4 / 9f));
            newCarbs = 0;
        }
        return new int[] {newKcal, protein, newCarbs, newFat};
    }

    private String changeCalories(Member me, Integer delta) {
        FoodProfile p = foodProfiles.findById(me.getId()).orElse(null);
        if (p == null || !p.hasTargets()) {
            throw new BadRequestException("Set your daily targets in Food settings first");
        }
        int floor = me.getSex() == Sex.MALE ? TargetCalculator.FLOOR_MALE : TargetCalculator.FLOOR_FEMALE;
        int[] t = adjustTargets(p.getKcalTarget(), nz(p.getProteinTarget()), nz(p.getCarbsTarget()),
                nz(p.getFatTarget()), delta, floor);
        p.setTargets(t[0], t[1], t[2], t[3]);
        return "New daily target: %d kcal (protein %d g, carbs %d g, fat %d g). Portions for new pots follow it."
                .formatted(t[0], t[1], t[2], t[3]);
    }

    private String switchGoal(Member me, CoachProposal proposal) {
        me.setGoal(proposal.getNewGoal());
        FoodProfile p = foodProfiles.findById(me.getId()).orElseGet(() -> foodProfiles.save(new FoodProfile(me.getId())));
        p.setGoalPacePct(proposal.getNewPacePct());
        foodProfiles.flush();
        try {
            var view = foodProfileService.acceptSuggestion(me.getId());
            return "Goal changed to lean bulk. New daily target: %d kcal (protein %d g).".formatted(view.targets().kcal(),
                    view.targets().protein());
        } catch (BadRequestException e) {
            return "Goal changed to lean bulk. " + e.getMessage();
        }
    }

    // ---- building the week ----

    private record Week(LocalDate start, LocalDate end, WeeklyReview.Result result, WeekStats stats, long weeksOnGoal) {
    }

    private Week week(Member me) {
        LocalDate today = me.localToday();
        LocalDate start = weekStart(today);
        LocalDate end = start.plusDays(6);
        FoodProfile food = foodProfiles.findById(me.getId()).orElse(new FoodProfile(me.getId()));

        ProgressData.Body body = data.body(me, start.minusDays(28), end);
        WeightTrend.Result weight = WeightTrend.compute(body.weight(), end);
        MeasurementTrend.Result waist = MeasurementTrend.compute(body.waist(), end);
        MeasurementTrend.Result hips = MeasurementTrend.compute(body.hips(), end);

        List<DatedSet> sets = data.sets(me, end.minusDays(55), end);
        Map<String, BigDecimal> refs = data.references(me);
        List<StrengthTrend.LiftSet> liftSets = ProgressData.liftSets(sets);
        List<LiftLine> lifts = data.mainLifts(me, sets, refs.keySet()).stream().map(e -> {
            StrengthTrend.Lift l = StrengthTrend.compute(e.id(), liftSets, end, refs.get(e.id()));
            return new LiftLine(e.name(), l.direction(), l.change4wPct(), l.recentBestKg(), l.backToReference());
        }).toList();

        SleepSummary.Result sleep = SleepSummary.compute(data.nights(me, start.minusDays(7), end), end);
        Adherence adherence = adherence(me, start, end, today);
        long weeksOnGoal = ProgressService.weeksOnGoal(me, end);

        boolean recentKcal = proposals.existsByMemberIdAndKindAndStatusAndDecidedAtAfter(me.getId(),
                ProposalKind.KCAL_CHANGE, ProposalStatus.ACCEPTED, Instant.now().minus(RECENT_KCAL_CHANGE));
        WeeklyReview.Result result = WeeklyReview.review(new WeeklyReview.Inputs(start, me.getGoal(),
                food.getGoalPacePct(), me.getSex(), food.getKcalTarget(), weight, waist.change4wCm(),
                (int) lifts.stream().filter(l -> l.direction() == StrengthTrend.Direction.UP).count(),
                (int) lifts.stream().filter(l -> l.direction() == StrengthTrend.Direction.DOWN).count(),
                lifts.stream().filter(LiftLine::backToReference).map(LiftLine::name).toList(),
                sleep.poorNights7(), adherence.mealsPlanned(), adherence.mealsOnPlan(), weeksOnGoal, recentKcal));

        var away = lifeEvents.activeKind(me.getId(), today)
                .filter(k -> k == LifeEventKind.ILLNESS || k == LifeEventKind.TRAVEL);
        if (away.isPresent() && result.proposals().stream().anyMatch(p -> p.kind() == ProposalKind.KCAL_CHANGE)) {
            List<WeeklyReview.Candidate> kept = result.proposals().stream()
                    .filter(p -> p.kind() != ProposalKind.KCAL_CHANGE).toList();
            List<String> notes = new java.util.ArrayList<>(result.notes());
            notes.add(away.get() == LifeEventKind.ILLNESS
                    ? "No calorie changes while you're ill. The coach looks again once you're better."
                    : "No calorie changes while you're away. The coach looks again once you're back.");
            result = new WeeklyReview.Result(result.verdict(), result.headline(), kept, notes);
        }

        WeekStats stats = new WeekStats(
                new WeightLine(weight.latestTrendKg(), weight.weeklyChangeKg(), weight.weeklyChangePct(),
                        weight.weighInsInWindow(), GoalPace.band(me.getGoal(), food.getGoalPacePct())),
                waist.latestCm(), waist.change4wCm(), hips.change4wCm(), lifts,
                new SleepLine(sleep.avgHours7(), sleep.avgQuality7(), sleep.poorNights7(), sleep.nightsLogged7()),
                adherence);
        return new Week(start, end, result, stats, weeksOnGoal);
    }

    private Adherence adherence(Member me, LocalDate start, LocalDate end, LocalDate today) {
        List<WorkoutSession> done = sessions.findByMemberIdAndDateBetweenOrderByDateDescStartedAtDesc(me.getId(), start,
                end).stream().filter(WorkoutSession::isFinished).toList();
        Integer planned = programs.activeProgram(me.getId()).map(p -> Math.min(7, p.getDays().size())).orElse(null);
        int mobility = (int) done.stream().filter(s -> s.getMobilityStatus() != null && s.getMobilityStatus().counts())
                .count();
        int cardioPlanned = (int) done.stream().filter(WorkoutSession::isCardioPlanned).count();
        int cardio = (int) done.stream().filter(s -> s.getCardioStatus() != null && s.getCardioStatus().counts()).count();

        LocalDate lastEaten = end.isAfter(today) ? today : end;
        List<Portion> meals = lastEaten.isBefore(start) ? List.of()
                : portions.findByMemberIdInAndEatDateBetween(List.of(me.getId()), start, lastEaten);
        int onPlan = (int) meals.stream().filter(p -> p.getStatus().onPlan()).count();

        List<DailyCheckin> days = checkins.findByMemberIdAndDateBetweenOrderByDateDesc(me.getId(), start, end);
        int creatine = (int) days.stream().filter(DailyCheckin::isCreatine).count();
        var steps = days.stream().map(DailyCheckin::getSteps).filter(Objects::nonNull).mapToInt(Integer::intValue)
                .average();
        return new Adherence(done.size(), planned, mobility, cardio, cardioPlanned, onPlan, meals.size(), creatine,
                me.isTakesCreatine(), steps.isPresent() ? (int) Math.round(steps.getAsDouble()) : null,
                me.getDailyStepTarget());
    }

    private void syncProposals(Member me, Week week) {
        List<CoachProposal> all = proposals.findByMemberIdOrderByCreatedAt(me.getId());
        Map<String, CoachProposal> byKey = new HashMap<>();
        for (CoachProposal p : all) {
            if (p.getStatus() == ProposalStatus.PENDING && p.getWeekStart().isBefore(week.start())) {
                p.decide(ProposalStatus.EXPIRED);
            }
            byKey.put(p.getRuleKey(), p);
        }
        Set<String> wanted = week.result().proposals().stream().map(WeeklyReview.Candidate::ruleKey)
                .collect(Collectors.toSet());
        for (CoachProposal p : all) {
            if (p.getStatus() == ProposalStatus.PENDING && p.getWeekStart().equals(week.start())
                    && !wanted.contains(p.getRuleKey())) {
                proposals.delete(p);
                byKey.remove(p.getRuleKey());
            }
        }
        for (WeeklyReview.Candidate c : week.result().proposals()) {
            CoachProposal existing = byKey.get(c.ruleKey());
            if (existing == null) {
                proposals.save(new CoachProposal(me.getId(), week.start(), c));
            } else if (existing.getStatus() == ProposalStatus.EXPIRED) {
                existing.reopen(week.start(), c);
            }
        }
        proposals.flush();
    }

    private CheckinView view(Member me, Week week) {
        List<ProposalView> list = proposals.findByMemberIdAndWeekStartOrderByCreatedAt(me.getId(), week.start())
                .stream().filter(p -> p.getStatus() != ProposalStatus.EXPIRED).map(ProposalView::of).toList();
        NoteView note = notes.findByMemberIdAndWeekStart(me.getId(), week.start())
                .map(n -> new NoteView(n.getMessage(), n.isByAi())).orElse(null);
        return new CheckinView(week.start(), week.end(), me.getGoal().name(), week.weeksOnGoal(),
                week.result().verdict(), week.result().headline(), week.stats(), week.result().notes(), list, note);
    }

    private CoachProposal owned(Member me, UUID id) {
        return proposals.findById(id).filter(p -> p.getMemberId().equals(me.getId()))
                .orElseThrow(() -> new NotFoundException("Proposal not found"));
    }

    private Member member(UUID id) {
        return members.findById(id).orElseThrow(() -> new NotFoundException("Member not found"));
    }

    private static int nz(Integer v) {
        return v == null ? 0 : v;
    }
}
