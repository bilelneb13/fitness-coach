package app.fitnesscoach.training.session;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.ConflictException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.training.TrainingMembers;
import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseLibrary;
import app.fitnesscoach.training.exercise.MovementPattern.Region;
import app.fitnesscoach.training.program.Program;
import app.fitnesscoach.training.program.ProgramDay;
import app.fitnesscoach.training.program.ProgramRepository;
import app.fitnesscoach.training.program.ProgramSlot;
import app.fitnesscoach.training.session.DoubleProgression.LoggedSet;
import app.fitnesscoach.training.session.SessionViews.BlocksRequest;
import app.fitnesscoach.training.session.SessionViews.CardioBlock;
import app.fitnesscoach.training.session.SessionViews.HistoryEntry;
import app.fitnesscoach.training.session.SessionViews.LastTime;
import app.fitnesscoach.training.session.SessionViews.MobilityBlock;
import app.fitnesscoach.training.session.SessionViews.SessionExercise;
import app.fitnesscoach.training.session.SessionViews.SessionSummary;
import app.fitnesscoach.training.session.SessionViews.SessionView;
import app.fitnesscoach.training.session.SessionViews.SetRequest;
import app.fitnesscoach.training.session.SessionViews.SetUpdate;
import app.fitnesscoach.training.session.SessionViews.SetView;
import app.fitnesscoach.training.session.SessionViews.SlotSettingsRequest;
import app.fitnesscoach.training.session.SessionViews.StartRequest;
import app.fitnesscoach.training.session.SessionViews.SwapRequest;
import app.fitnesscoach.training.session.SessionViews.TogetherView;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Training sessions: start, log sets fast, swap exercises, check off the blocks, finish. Owner only. */
@Service
public class SessionService {

    private static final int MAX_HISTORY = 12;

    private final WorkoutSessionRepository sessions;
    private final SetLogRepository sets;
    private final SessionSwapRepository swaps;
    private final TogetherSessionRepository togethers;
    private final ProgramRepository programs;
    private final ExerciseLibrary library;
    private final TrainingMembers members;

    public SessionService(WorkoutSessionRepository sessions, SetLogRepository sets, SessionSwapRepository swaps,
                          TogetherSessionRepository togethers, ProgramRepository programs, ExerciseLibrary library,
                          TrainingMembers members) {
        this.sessions = sessions;
        this.sets = sets;
        this.swaps = swaps;
        this.togethers = togethers;
        this.programs = programs;
        this.library = library;
        this.members = members;
    }

    // ---- Starting and finishing ----

    @Transactional
    public SessionView start(UUID memberId, StartRequest request) {
        Member me = members.get(memberId);
        sessions.findFirstByMemberIdAndFinishedAtIsNullOrderByStartedAtDesc(memberId).ifPresent(open -> {
            throw new ConflictException("Finish or discard the session you already started");
        });
        LocalDate date = request.date() != null ? request.date() : members.today(me);

        ProgramDay day = null;
        if (request.programDayId() != null) {
            day = programs.findDay(request.programDayId())
                    .filter(d -> d.getProgram().getMemberId().equals(memberId))
                    .orElseThrow(() -> new NotFoundException("Program day not found"));
        }
        TogetherSession together = null;
        if (request.togetherId() != null) {
            together = togethers.findById(request.togetherId())
                    .filter(t -> t.getHouseholdId().equals(me.getHousehold().getId()))
                    .orElseThrow(() -> new NotFoundException("Together session not found"));
            if (!together.getDate().equals(date)) {
                throw new BadRequestException("That together session was for another day");
            }
        }

        List<WorkoutSession> finished = sessions.findByMemberIdAndFinishedAtIsNotNullOrderByDateDescFinishedAtDesc(memberId);
        boolean cardioMissedTwice = NeverMissTwice.state(Block.CARDIO, finished) == NeverMissTwice.State.MISSED_TWICE;
        boolean mobilityMissedTwice =
                NeverMissTwice.state(Block.MOBILITY, finished) == NeverMissTwice.State.MISSED_TWICE;
        Block leadWith = cardioMissedTwice ? Block.CARDIO : mobilityMissedTwice ? Block.MOBILITY : null;
        boolean cardioPlanned = (day != null && day.isCardioFinisher()) || cardioMissedTwice;

        TimeSlot slot = request.timeSlot() != null ? request.timeSlot() : defaultSlot(me);
        WorkoutSession session = new WorkoutSession(memberId, day == null ? null : day.getId(),
                day == null ? "Free session" : day.getName(), date, slot, cardioPlanned, leadWith);
        if (together != null) {
            session.setTogetherId(together.getId());
            List<WorkoutSession> group = sessions.findByTogetherId(together.getId());
            if (group.stream().anyMatch(WorkoutSession::isCardioPlanned)) {
                session.setCardioPlanned(true);
            }
            if (session.isCardioPlanned()) {
                group.forEach(s -> s.setCardioPlanned(true));
            }
            // The warm-up is shared, so if a partner already did it, it is done for you too.
            group.stream().map(WorkoutSession::getMobilityStatus).filter(Objects::nonNull).findFirst()
                    .ifPresent(session::setMobilityStatus);
        }
        return view(me, sessions.save(session));
    }

    @Transactional
    public SessionView finish(UUID memberId, UUID sessionId) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        if (!session.isFinished()) {
            session.finish();
        }
        return view(me, session);
    }

    @Transactional
    public void discard(UUID memberId, UUID sessionId) {
        sessions.delete(owned(memberId, sessionId));
    }

    @Transactional
    public SessionView setTimeSlot(UUID memberId, UUID sessionId, TimeSlot slot) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        session.setTimeSlot(slot);
        return view(me, session);
    }

    /** Invites the household to train together today: shared warm-up and finisher, separate lifts. */
    @Transactional
    public SessionView trainTogether(UUID memberId, UUID sessionId) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        if (session.getTogetherId() == null) {
            TogetherSession together = togethers.save(
                    new TogetherSession(me.getHousehold().getId(), memberId, session.getDate()));
            session.setTogetherId(together.getId());
        }
        return view(me, session);
    }

    // ---- Blocks ----

    @Transactional
    public SessionView updateBlocks(UUID memberId, UUID sessionId, BlocksRequest request) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        List<WorkoutSession> targets = session.getTogetherId() == null
                ? List.of(session)
                : sessions.findByTogetherId(session.getTogetherId());
        for (WorkoutSession s : targets) {
            if (request.mobility() != null) {
                s.setMobilityStatus(request.mobility());
            }
            if (request.cardio() != null) {
                s.setCardioPlanned(true);
                s.setCardioStatus(request.cardio());
            }
        }
        return view(me, session);
    }

    // ---- Sets and swaps ----

    @Transactional
    public SessionView logSet(UUID memberId, UUID sessionId, SetRequest request) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        library.requireKnown(me.getHousehold().getId(), request.exerciseId());
        if (request.slotId() != null) {
            slotOf(session, request.slotId());
        }
        List<SetLog> existing = request.slotId() != null
                ? sets.findBySessionIdAndSlotIdOrderBySetNumber(sessionId, request.slotId())
                : sets.findBySessionIdAndExerciseIdOrderBySetNumber(sessionId, request.exerciseId()).stream()
                        .filter(l -> l.getSlotId() == null).toList();
        int number = existing.stream().mapToInt(SetLog::getSetNumber).max().orElse(0) + 1;
        sets.save(new SetLog(sessionId, request.slotId(), request.exerciseId(), number, request.weightKg(),
                request.reps(), request.rir(), request.restSeconds(), Boolean.TRUE.equals(request.restEstimated())));
        return view(me, session);
    }

    @Transactional
    public SessionView updateSet(UUID memberId, UUID sessionId, UUID setId, SetUpdate update) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        SetLog log = ownedSet(sessionId, setId);
        log.update(update.weightKg(), update.reps(), update.rir());
        return view(me, session);
    }

    @Transactional
    public SessionView deleteSet(UUID memberId, UUID sessionId, UUID setId) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        sets.delete(ownedSet(sessionId, setId));
        return view(me, session);
    }

    /**
     * Swaps the exercise in a slot for this session. Each exercise keeps its own progression history,
     * and the slot remembers what was done in it, so nothing is lost either way. With {@code permanent},
     * the program itself changes too.
     */
    @Transactional
    public SessionView swap(UUID memberId, UUID sessionId, SwapRequest request) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        library.requireKnown(me.getHousehold().getId(), request.exerciseId());
        ProgramSlot slot = slotOf(session, request.slotId());
        if (Boolean.TRUE.equals(request.permanent())) {
            slot.setExerciseId(request.exerciseId());
            slot.getDay().getProgram().touch();
        }
        Optional<SessionSwap> existing = swaps.findBySessionIdAndSlotId(sessionId, slot.getId());
        if (slot.getExerciseId().equals(request.exerciseId())) {
            existing.ifPresent(swaps::delete);
        } else if (existing.isPresent()) {
            existing.get().setExerciseId(request.exerciseId());
        } else {
            swaps.save(new SessionSwap(sessionId, slot.getId(), request.exerciseId()));
        }
        return view(me, session);
    }

    /** Keeps the rest time and weight step chosen during a session in the program, so they are there next time. */
    @Transactional
    public SessionView updateSlotSettings(UUID memberId, UUID sessionId, UUID slotId, SlotSettingsRequest request) {
        Member me = members.get(memberId);
        WorkoutSession session = owned(memberId, sessionId);
        ProgramSlot slot = slotOf(session, slotId);
        if (request.restSeconds() != null) {
            slot.setRestSeconds(request.restSeconds());
        }
        if (request.weightStepKg() != null) {
            slot.setWeightStepKg(request.weightStepKg());
        }
        slot.getDay().getProgram().touch();
        return view(me, session);
    }

    // ---- Reading ----

    @Transactional(readOnly = true)
    public SessionView get(UUID memberId, UUID sessionId) {
        return view(members.get(memberId), owned(memberId, sessionId));
    }

    @Transactional(readOnly = true)
    public Optional<WorkoutSession> open(UUID memberId) {
        return sessions.findFirstByMemberIdAndFinishedAtIsNullOrderByStartedAtDesc(memberId);
    }

    @Transactional(readOnly = true)
    public List<SessionSummary> list(UUID memberId, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || from.plusDays(400).isBefore(to)) {
            throw new BadRequestException("Date range must be in order and at most a year");
        }
        return sessions.findByMemberIdAndDateBetweenOrderByDateDescStartedAtDesc(memberId, from, to).stream()
                .map(this::summary)
                .toList();
    }

    public SessionSummary summary(WorkoutSession s) {
        int count = sets.findBySessionIdOrderByLoggedAt(s.getId()).size();
        return new SessionSummary(s.getId(), s.getDate(), s.getDayName(), s.getTimeSlot(), s.isFinished(), count,
                s.getMobilityStatus(), s.isCardioPlanned(), s.getCardioStatus(), s.getTogetherId() != null);
    }

    /** This member's history for one exercise, newest first, with an estimated one-rep max per session. */
    @Transactional(readOnly = true)
    public List<HistoryEntry> history(UUID memberId, String exerciseId) {
        Member me = members.get(memberId);
        library.get(me.getHousehold().getId(), exerciseId);
        return sets.sessionsWithExercise(memberId, exerciseId, PageRequest.of(0, MAX_HISTORY)).stream()
                .map(s -> {
                    List<SetLog> logs = sets.findBySessionIdAndExerciseIdOrderBySetNumber(s.getId(), exerciseId);
                    BigDecimal best = logs.stream()
                            .map(l -> estimatedOneRepMax(l.getWeightKg(), l.getReps()))
                            .max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
                    return new HistoryEntry(s.getDate(), s.getDayName(), logs.stream().map(SessionService::setView).toList(),
                            best);
                })
                .toList();
    }

    /** Epley estimate, the usual formula for sets of up to about 10 reps. */
    public static BigDecimal estimatedOneRepMax(BigDecimal weightKg, int reps) {
        if (reps <= 0) {
            return BigDecimal.ZERO;
        }
        if (reps == 1) {
            return weightKg.setScale(1, RoundingMode.HALF_UP);
        }
        return weightKg.multiply(BigDecimal.ONE.add(BigDecimal.valueOf(reps).divide(BigDecimal.valueOf(30), 4,
                RoundingMode.HALF_UP))).setScale(1, RoundingMode.HALF_UP);
    }

    /** The last finished session in which this member did the exercise, with its sets. */
    public Optional<LastTime> lastTime(UUID memberId, String exerciseId, String exerciseName, UUID excludeSession) {
        return sets.sessionsWithExercise(memberId, exerciseId, PageRequest.of(0, 2)).stream()
                .filter(s -> !s.getId().equals(excludeSession))
                .findFirst()
                .map(s -> new LastTime(s.getDate(), exerciseName,
                        sets.findBySessionIdAndExerciseIdOrderBySetNumber(s.getId(), exerciseId).stream()
                                .map(SessionService::setView).toList()));
    }

    // ---- Building the view ----

    private SessionView view(Member me, WorkoutSession session) {
        UUID household = me.getHousehold().getId();
        Map<String, Exercise> cache = new LinkedHashMap<>();
        java.util.function.Function<String, Exercise> exercise =
                id -> cache.computeIfAbsent(id, k -> library.find(household, k).orElse(null));

        List<SetLog> logged = sets.findBySessionIdOrderByLoggedAt(session.getId());
        Map<UUID, String> swapped = new LinkedHashMap<>();
        swaps.findBySessionId(session.getId()).forEach(s -> swapped.put(s.getSlotId(), s.getExerciseId()));

        List<SessionExercise> exercises = new ArrayList<>();
        Set<Region> regions = EnumSet.noneOf(Region.class);
        Optional<ProgramDay> day = dayOf(session);
        for (ProgramSlot slot : day.map(ProgramDay::getSlots).orElse(List.of())) {
            Exercise planned = exercise.apply(slot.getExerciseId());
            String doneId = swapped.getOrDefault(slot.getId(), slot.getExerciseId());
            Exercise done = exercise.apply(doneId);
            if (done == null) {
                continue;
            }
            regions.add(done.pattern().region());
            List<SetView> slotSets = logged.stream()
                    .filter(l -> slot.getId().equals(l.getSlotId()))
                    .map(SessionService::setView).toList();
            Optional<LastTime> last = lastTime(me.getId(), done.id(), done.name(), session.getId());
            LastTime slotLast = last.isPresent() ? null : slotLastTime(me.getId(), slot.getId(), session.getId(), exercise);
            BigDecimal step = slot.getWeightStepKg() != null ? slot.getWeightStepKg() : done.equipment().defaultStepKg();
            DoubleProgression.Target target = DoubleProgression.next(slot.getSets(), slot.getRepMin(), slot.getRepMax(),
                    step, last.map(l -> l.sets().stream().map(s -> new LoggedSet(s.weightKg(), s.reps())).toList())
                            .orElse(List.of()));
            exercises.add(new SessionExercise(slot.getId(), done, planned, !doneId.equals(slot.getExerciseId()),
                    slot.getSets(), slot.getRepMin(), slot.getRepMax(), slot.getRestSeconds(), step, target,
                    last.orElse(null), slotLast, slotSets));
        }
        // Exercises added on the spot, outside the program.
        Map<String, List<SetView>> extras = new LinkedHashMap<>();
        logged.stream().filter(l -> l.getSlotId() == null)
                .forEach(l -> extras.computeIfAbsent(l.getExerciseId(), k -> new ArrayList<>()).add(setView(l)));
        extras.forEach((id, list) -> {
            Exercise e = exercise.apply(id);
            if (e != null) {
                regions.add(e.pattern().region());
                Optional<LastTime> last = lastTime(me.getId(), id, e.name(), session.getId());
                DoubleProgression.Target target = DoubleProgression.next(3, 8, 12, e.equipment().defaultStepKg(),
                        last.map(l -> l.sets().stream().map(s -> new LoggedSet(s.weightKg(), s.reps())).toList())
                                .orElse(List.of()));
                exercises.add(new SessionExercise(null, e, null, false, 3, 8, 12, null,
                        e.equipment().defaultStepKg(), target, last.orElse(null), null, list));
            }
        });

        TogetherView together = null;
        if (session.getTogetherId() != null) {
            List<String> partners = new ArrayList<>();
            for (WorkoutSession other : sessions.findByTogetherId(session.getTogetherId())) {
                if (!other.getId().equals(session.getId())) {
                    partners.add(members.get(other.getMemberId()).getDisplayName());
                    dayOf(other).ifPresent(d -> d.getSlots().forEach(s -> {
                        Exercise e = exercise.apply(s.getExerciseId());
                        if (e != null) {
                            regions.add(e.pattern().region());
                        }
                    }));
                }
            }
            together = new TogetherView(session.getTogetherId(), partners);
        }

        return new SessionView(session.getId(), session.getDate(), session.getDayName(), session.getProgramDayId(),
                session.getTimeSlot(), session.isFinished(), session.getStartedAt(), session.getFinishedAt(),
                session.getLeadWith(), together,
                new MobilityBlock(WarmupPlanner.mobility(regions), session.getMobilityStatus()),
                new CardioBlock(session.isCardioPlanned(), WarmupPlanner.cardio(), session.getCardioStatus()),
                exercises);
    }

    private LastTime slotLastTime(UUID memberId, UUID slotId, UUID excludeSession,
                                  java.util.function.Function<String, Exercise> exercise) {
        return sets.sessionsWithSlot(memberId, slotId, PageRequest.of(0, 2)).stream()
                .filter(s -> !s.getId().equals(excludeSession))
                .findFirst()
                .map(s -> {
                    List<SetLog> logs = sets.findBySessionIdAndSlotIdOrderBySetNumber(s.getId(), slotId);
                    Exercise e = logs.isEmpty() ? null : exercise.apply(logs.get(0).getExerciseId());
                    return new LastTime(s.getDate(), e == null ? "" : e.name(),
                            logs.stream().map(SessionService::setView).toList());
                })
                .orElse(null);
    }

    private Optional<ProgramDay> dayOf(WorkoutSession session) {
        if (session.getProgramDayId() == null) {
            return Optional.empty();
        }
        return programs.findDay(session.getProgramDayId());
    }

    private ProgramSlot slotOf(WorkoutSession session, UUID slotId) {
        return dayOf(session)
                .flatMap(d -> d.getSlots().stream().filter(s -> s.getId().equals(slotId)).findFirst())
                .orElseThrow(() -> new BadRequestException("That exercise is not part of this session's day"));
    }

    private WorkoutSession owned(UUID memberId, UUID sessionId) {
        return sessions.findById(sessionId)
                .filter(s -> s.getMemberId().equals(memberId))
                .orElseThrow(() -> new NotFoundException("Session not found"));
    }

    private SetLog ownedSet(UUID sessionId, UUID setId) {
        return sets.findById(setId)
                .filter(l -> l.getSessionId().equals(sessionId))
                .orElseThrow(() -> new NotFoundException("Set not found"));
    }

    private static SetView setView(SetLog l) {
        return new SetView(l.getId(), l.getSetNumber(), l.getWeightKg().stripTrailingZeros(), l.getReps(), l.getRir(),
                l.getRestSeconds(), l.isRestEstimated());
    }

    /** The person's usual slot, or a guess from the clock. */
    public TimeSlot defaultSlot(Member me) {
        if (me.getDefaultTimeSlot() != null) {
            return me.getDefaultTimeSlot();
        }
        LocalTime now;
        try {
            now = LocalTime.now(ZoneId.of(me.getTimezone()));
        } catch (RuntimeException e) {
            now = LocalTime.now();
        }
        return now.isBefore(LocalTime.of(14, 0)) ? TimeSlot.AFTER_BREAKFAST : TimeSlot.EVENING;
    }

    /** Used by the program screen to say which day comes next in the rotation. */
    public Optional<ProgramDay> nextDay(UUID memberId, Program program) {
        if (program.getDays().isEmpty()) {
            return Optional.empty();
        }
        for (WorkoutSession s : sessions.findByMemberIdAndFinishedAtIsNotNullOrderByDateDescFinishedAtDesc(memberId)) {
            if (s.getProgramDayId() == null) {
                continue;
            }
            Optional<ProgramDay> last = program.day(s.getProgramDayId());
            if (last.isPresent()) {
                int next = (program.getDays().indexOf(last.get()) + 1) % program.getDays().size();
                return Optional.of(program.getDays().get(next));
            }
        }
        return Optional.of(program.getDays().get(0));
    }

    public List<WorkoutSession> finishedNewestFirst(UUID memberId) {
        return sessions.findByMemberIdAndFinishedAtIsNotNullOrderByDateDescFinishedAtDesc(memberId);
    }
}
