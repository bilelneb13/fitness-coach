package app.fitnesscoach.push;

import app.fitnesscoach.checkin.DailyCheckin;
import app.fitnesscoach.checkin.DailyCheckinRepository;
import app.fitnesscoach.coach.CoachService;
import app.fitnesscoach.coach.ProposalStatus;
import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.food.nutrition.MealType;
import app.fitnesscoach.food.plan.PlanService;
import app.fitnesscoach.food.plan.PlanViews.PortionLine;
import app.fitnesscoach.life.LifeEventService;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.member.MemberRepository;
import app.fitnesscoach.training.program.Program;
import app.fitnesscoach.training.program.ProgramService;
import app.fitnesscoach.training.session.Block;
import app.fitnesscoach.training.session.NeverMissTwice;
import app.fitnesscoach.training.session.SessionService;
import app.fitnesscoach.training.session.WorkoutSession;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Builds each person's notification context, asks the planner what's due, and delivers it to their devices. */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final MemberRepository members;
    private final PushSubscriptionRepository subscriptions;
    private final NotificationLogRepository logs;
    private final PushSender sender;
    private final ProgramService programs;
    private final SessionService sessions;
    private final DailyCheckinRepository checkins;
    private final PlanService plan;
    private final CoachService coach;
    private final LifeEventService lifeEvents;

    public NotificationService(MemberRepository members, PushSubscriptionRepository subscriptions,
                               NotificationLogRepository logs, PushSender sender, ProgramService programs,
                               SessionService sessions, DailyCheckinRepository checkins, PlanService plan,
                               CoachService coach, LifeEventService lifeEvents) {
        this.members = members;
        this.subscriptions = subscriptions;
        this.logs = logs;
        this.sender = sender;
        this.programs = programs;
        this.sessions = sessions;
        this.checkins = checkins;
        this.plan = plan;
        this.coach = coach;
        this.lifeEvents = lifeEvents;
    }

    public record Settings(boolean on, LocalTime quietStart, LocalTime quietEnd, LocalTime morningAt,
                           LocalTime eveningAt) {
    }

    public record SentView(NotificationKind kind, String title, String body, int delivered, Instant sentAt) {
    }

    // ---- scheduled run ----

    /** Sends whatever is due for one person now. Returns how many notifications were decided. */
    @Transactional
    public int runFor(UUID memberId, Instant at) {
        Member me = members.findById(memberId).orElse(null);
        if (me == null || !me.isNotificationsOn()) {
            return 0;
        }
        List<PushSubscription> devices = subscriptions.findByMemberId(memberId);
        if (devices.isEmpty()) {
            return 0;
        }
        LocalDateTime now = me.localNow(at);
        List<NotificationPlanner.Planned> due = NotificationPlanner.due(context(me, now));
        for (NotificationPlanner.Planned p : due) {
            deliver(me, now.toLocalDate(), p, devices);
        }
        return due.size();
    }

    NotificationPlanner.Context context(Member me, LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        List<NotificationLog> sent = logs.findByMemberIdAndLocalDate(me.getId(), today);
        int sentToday = (int) sent.stream().filter(l -> l.getKind() != NotificationKind.TEST).count();
        Set<String> keys = sent.stream().map(NotificationLog::getDedupeKey).collect(Collectors.toCollection(HashSet::new));

        Program program = programs.activeProgram(me.getId()).orElse(null);
        String next = program == null ? null : sessions.nextDay(me.getId(), program).map(d -> d.getName()).orElse(null);
        List<WorkoutSession> finished = sessions.finishedNewestFirst(me.getId());
        LocalDate monday = today.with(DayOfWeek.MONDAY);
        int thisWeek = (int) finished.stream().filter(s -> !s.getDate().isBefore(monday)).count();
        NeverMissTwice.State mobility = NeverMissTwice.state(Block.MOBILITY, finished);
        NeverMissTwice.State cardio = NeverMissTwice.state(Block.CARDIO, finished);
        UUID lastSession = finished.isEmpty() ? null : finished.getFirst().getId();
        // The never-miss-twice key spans days: it was maybe sent before today.
        if (lastSession != null && logs.existsByMemberIdAndDedupeKey(me.getId(), "nmt:" + lastSession)) {
            keys.add("nmt:" + lastSession);
        }

        List<PortionLine> meals = plan.day(me.getId(), today).portions();
        String lunch = meals.stream().filter(l -> l.meal() == MealType.LUNCH).map(PortionLine::recipeName).findFirst()
                .orElse(null);
        String dinner = meals.stream().filter(l -> l.meal() == MealType.DINNER).map(PortionLine::recipeName)
                .findFirst().orElse(null);

        DailyCheckin c = checkins.findByMemberIdAndDate(me.getId(), today).orElse(null);
        boolean checkinDone = c != null && (c.getSleepHours() != null || c.getSleepQuality() != null);
        boolean creatineDue = me.isTakesCreatine() && (c == null || !c.isCreatine());

        long pending = 0;
        if (now.getDayOfWeek() == DayOfWeek.SUNDAY && NotificationPlanner.inWindow(now.toLocalTime(),
                NotificationPlanner.WEEKLY_AT)) {
            pending = coach.checkin(me.getId()).proposals().stream()
                    .filter(p -> p.status() == ProposalStatus.PENDING).count();
        }
        return new NotificationPlanner.Context(now, me.getDisplayName(), me.getCoachTone(), me.getMorningPushAt(),
                me.getEveningPushAt(), me.getQuietStart(), me.getQuietEnd(), sentToday, keys, next, thisWeek,
                program == null ? null : Math.min(7, program.getDays().size()), lunch, dinner,
                me.getDailyStepTarget(), checkinDone, creatineDue, mobility, cardio, lastSession, pending,
                lifeEvents.activeKind(me.getId(), today).orElse(null));
    }

    private int deliver(Member me, LocalDate date, NotificationPlanner.Planned p, List<PushSubscription> devices) {
        int delivered = 0;
        String json = json(p);
        for (PushSubscription s : devices) {
            switch (sender.send(s, json)) {
                case DELIVERED -> {
                    delivered++;
                    s.sent();
                }
                case GONE -> subscriptions.delete(s);
                case FAILED -> { }
            }
        }
        try {
            logs.saveAndFlush(new NotificationLog(me.getId(), p.kind(), p.dedupeKey(), date, p.title(), p.body(),
                    delivered));
        } catch (DataIntegrityViolationException e) {
            log.debug("Notification {} already logged", p.dedupeKey());
        }
        return delivered;
    }

    static String json(NotificationPlanner.Planned p) {
        return "{\"title\":%s,\"body\":%s,\"url\":%s,\"tag\":%s}".formatted(quote(p.title()), quote(p.body()),
                quote(p.url()), quote(p.kind().name()));
    }

    private static String quote(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (char ch : s.toCharArray()) {
            switch (ch) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                default -> {
                    if (ch < 0x20) {
                        b.append(String.format("\\u%04x", (int) ch));
                    } else {
                        b.append(ch);
                    }
                }
            }
        }
        return b.append('"').toString();
    }

    // ---- devices and settings ----

    @Transactional
    public void subscribe(UUID memberId, String endpoint, String p256dh, String auth, String userAgent) {
        try {
            EcKeys.publicKey(EcKeys.b64(p256dh));
            if (EcKeys.b64(auth).length != 16 || !endpoint.startsWith("https://")) {
                throw new IllegalArgumentException();
            }
        } catch (Exception e) {
            throw new BadRequestException("This browser's subscription doesn't look valid");
        }
        subscriptions.findByEndpoint(endpoint).ifPresentOrElse(
                s -> s.update(memberId, p256dh, auth, userAgent),
                () -> subscriptions.save(new PushSubscription(memberId, endpoint, p256dh, auth, userAgent)));
    }

    @Transactional
    public void unsubscribe(UUID memberId, String endpoint) {
        subscriptions.findByEndpoint(endpoint).filter(s -> s.getMemberId().equals(memberId))
                .ifPresent(subscriptions::delete);
    }

    @Transactional(readOnly = true)
    public int deviceCount(UUID memberId) {
        return subscriptions.findByMemberId(memberId).size();
    }

    /** "Send a test": straight to every device of yours, outside the cap. */
    @Transactional
    public int test(UUID memberId) {
        Member me = member(memberId);
        List<PushSubscription> devices = subscriptions.findByMemberId(memberId);
        if (devices.isEmpty()) {
            throw new BadRequestException("Turn on notifications on this device first");
        }
        LocalDateTime now = me.localNow(Instant.now());
        return deliver(me, now.toLocalDate(), new NotificationPlanner.Planned(NotificationKind.TEST,
                "test:" + Instant.now().toEpochMilli(), "Coach", "Notifications work. See you tomorrow morning.", "/"),
                devices);
    }

    @Transactional(readOnly = true)
    public Settings settings(UUID memberId) {
        Member me = member(memberId);
        return new Settings(me.isNotificationsOn(), me.getQuietStart(), me.getQuietEnd(), me.getMorningPushAt(),
                me.getEveningPushAt());
    }

    @Transactional
    public Settings update(UUID memberId, Settings s) {
        Member me = member(memberId);
        if (NotificationPlanner.inQuietHours(s.morningAt(), s.quietStart(), s.quietEnd())
                || NotificationPlanner.inQuietHours(s.eveningAt(), s.quietStart(), s.quietEnd())) {
            throw new BadRequestException("Morning and evening times must be outside your quiet hours");
        }
        me.updateNotificationSettings(s.on(), s.quietStart(), s.quietEnd(), s.morningAt(), s.eveningAt());
        return settings(memberId);
    }

    @Transactional(readOnly = true)
    public List<SentView> recent(UUID memberId) {
        return logs.findTop20ByMemberIdOrderBySentAtDesc(memberId).stream()
                .map(l -> new SentView(l.getKind(), l.getTitle(), l.getBody(), l.getDelivered(), l.getSentAt()))
                .toList();
    }

    private Member member(UUID id) {
        return members.findById(id).orElseThrow(() -> new NotFoundException("Member not found"));
    }
}
