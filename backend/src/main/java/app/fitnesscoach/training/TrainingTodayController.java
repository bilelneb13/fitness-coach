package app.fitnesscoach.training;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.checkin.CheckinService;
import app.fitnesscoach.checkin.CheckinService.CheckinView;
import app.fitnesscoach.checkin.DailyCheckin;
import app.fitnesscoach.checkin.DailyCheckinRepository;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.training.program.Program;
import app.fitnesscoach.training.program.ProgramService;
import app.fitnesscoach.training.proposal.ProposalRepository;
import app.fitnesscoach.training.proposal.ProposalStatus;
import app.fitnesscoach.training.session.Block;
import app.fitnesscoach.training.session.NeverMissTwice;
import app.fitnesscoach.training.session.SessionService;
import app.fitnesscoach.training.session.SessionViews.SessionSummary;
import app.fitnesscoach.training.session.TimeSlot;
import app.fitnesscoach.training.session.TogetherSessionRepository;
import app.fitnesscoach.training.session.WorkoutSession;
import app.fitnesscoach.training.session.WorkoutSessionRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The training tab's home: what's next, open session, habit nudges, today's check-in. */
@RestController
@RequestMapping("/api/training")
public class TrainingTodayController {

    private static final BigDecimal SHORT_NIGHT_HOURS = new BigDecimal("6");

    private final TrainingMembers members;
    private final ProgramService programs;
    private final SessionService sessions;
    private final WorkoutSessionRepository sessionRepository;
    private final TogetherSessionRepository togethers;
    private final ProposalRepository proposals;
    private final CheckinService checkins;
    private final DailyCheckinRepository checkinRepository;

    public TrainingTodayController(TrainingMembers members, ProgramService programs, SessionService sessions,
                                   WorkoutSessionRepository sessionRepository, TogetherSessionRepository togethers,
                                   ProposalRepository proposals, CheckinService checkins,
                                   DailyCheckinRepository checkinRepository) {
        this.members = members;
        this.programs = programs;
        this.sessions = sessions;
        this.sessionRepository = sessionRepository;
        this.togethers = togethers;
        this.proposals = proposals;
        this.checkins = checkins;
        this.checkinRepository = checkinRepository;
    }

    public record DayChoice(UUID id, String name, boolean cardioFinisher) {
    }

    public record ProgramRef(UUID id, String name) {
    }

    public record TogetherInvite(UUID togetherId, String partnerName, String dayName) {
    }

    public record TodayView(LocalDate date, ProgramRef program, List<DayChoice> days, UUID nextDayId,
                            SessionSummary openSession, List<SessionSummary> recent, int sessionsThisWeek,
                            NeverMissTwice.State mobility, NeverMissTwice.State cardio, List<String> nudges,
                            List<TogetherInvite> togetherInvites, long pendingProposals, TimeSlot defaultTimeSlot,
                            CheckinView checkin) {
    }

    public record TrainingSettings(TimeSlot defaultTimeSlot, @NotNull LocalTime bedtime, boolean takesCreatine,
                                   boolean usesCaffeine, @Min(0) @Max(50_000) int dailyStepTarget) {
    }

    @GetMapping("/today")
    @Transactional(readOnly = true)
    public TodayView today(CurrentMember current) {
        Member me = members.get(current.id());
        LocalDate today = members.today(me);
        Program program = programs.activeProgram(me.getId()).orElse(null);

        List<DayChoice> days = program == null ? List.of() : program.getDays().stream()
                .map(d -> new DayChoice(d.getId(), d.getName(), d.isCardioFinisher())).toList();
        UUID next = program == null ? null : sessions.nextDay(me.getId(), program).map(d -> d.getId()).orElse(null);

        List<WorkoutSession> finished = sessions.finishedNewestFirst(me.getId());
        NeverMissTwice.State mobility = NeverMissTwice.state(Block.MOBILITY, finished);
        NeverMissTwice.State cardio = NeverMissTwice.state(Block.CARDIO, finished);

        LocalDate monday = today.with(DayOfWeek.MONDAY);
        int thisWeek = (int) finished.stream().filter(s -> !s.getDate().isBefore(monday)).count();

        List<TogetherInvite> invites = new ArrayList<>();
        for (var t : togethers.findByHouseholdIdAndDate(me.getHousehold().getId(), today)) {
            List<WorkoutSession> group = sessionRepository.findByTogetherId(t.getId());
            boolean mine = group.stream().anyMatch(s -> s.getMemberId().equals(me.getId()));
            if (!mine && !t.getCreatedBy().equals(me.getId())) {
                String dayName = group.stream().findFirst().map(WorkoutSession::getDayName).orElse("");
                invites.add(new TogetherInvite(t.getId(), members.get(t.getCreatedBy()).getDisplayName(), dayName));
            }
        }

        return new TodayView(today,
                program == null ? null : new ProgramRef(program.getId(), program.getName()),
                days, next,
                sessions.open(me.getId()).map(sessions::summary).orElse(null),
                finished.stream().limit(5).map(sessions::summary).toList(),
                thisWeek, mobility, cardio, nudges(me, today, mobility, cardio), invites,
                program == null ? 0 : proposals.countByProgramIdAndStatus(program.getId(), ProposalStatus.PENDING),
                sessions.defaultSlot(me),
                checkins.get(me.getId(), today));
    }

    private List<String> nudges(Member me, LocalDate today, NeverMissTwice.State mobility, NeverMissTwice.State cardio) {
        List<String> out = new ArrayList<>();
        switch (mobility) {
            case MISSED_TWICE -> out.add("Warm-up skipped twice in a row. Today's session opens with it: even the "
                    + "3-minute version counts.");
            case MISSED_ONCE -> out.add("Warm-up skipped last time. Never miss twice: 3 minutes is enough today.");
            default -> { }
        }
        switch (cardio) {
            case MISSED_TWICE -> out.add("Cardio finisher skipped twice in a row. Today you start with it: 5 easy "
                    + "minutes is the minimum.");
            case MISSED_ONCE -> out.add("Cardio skipped last time. Never miss twice: the 5-minute version counts.");
            default -> { }
        }
        List<DailyCheckin> lastTwo = checkinRepository.findByMemberIdAndDateBetweenOrderByDateDesc(me.getId(),
                today.minusDays(1), today);
        if (lastTwo.size() == 2 && lastTwo.stream().allMatch(TrainingTodayController::poorNight)) {
            out.add("Two poor nights in a row. Consider a lighter session: one set less per exercise, and stop "
                    + "2–3 reps short of failure.");
        }
        return out;
    }

    private static boolean poorNight(DailyCheckin c) {
        boolean short_ = c.getSleepHours() != null && c.getSleepHours().compareTo(SHORT_NIGHT_HOURS) < 0;
        boolean bad = c.getSleepQuality() != null && c.getSleepQuality() <= 2;
        return short_ || bad;
    }

    @GetMapping("/settings")
    @Transactional(readOnly = true)
    public TrainingSettings settings(CurrentMember current) {
        Member me = members.get(current.id());
        return new TrainingSettings(me.getDefaultTimeSlot(), me.getBedtime(), me.isTakesCreatine(),
                me.isUsesCaffeine(), me.getDailyStepTarget());
    }

    @PutMapping("/settings")
    @Transactional
    public TrainingSettings updateSettings(CurrentMember current, @Valid @RequestBody TrainingSettings body) {
        Member me = members.get(current.id());
        me.updateTrainingSettings(body.defaultTimeSlot(), body.bedtime(), body.takesCreatine(), body.usesCaffeine(),
                body.dailyStepTarget());
        return settings(current);
    }
}
