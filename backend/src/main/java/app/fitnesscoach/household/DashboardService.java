package app.fitnesscoach.household;

import app.fitnesscoach.checkin.DailyCheckin;
import app.fitnesscoach.checkin.DailyCheckinRepository;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.member.MemberRepository;
import app.fitnesscoach.progress.ProgressData;
import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseLibrary;
import app.fitnesscoach.training.program.ProgramService;
import app.fitnesscoach.training.session.SetLogRepository;
import app.fitnesscoach.training.session.WorkoutSession;
import app.fitnesscoach.training.session.WorkoutSessionRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The read-only household dashboard and wins feed. It shows completion (sessions, warm-ups, cardio, check-in
 * streaks) and personal bests, never weight, measurements, food or targets. There is no way to poke the other person.
 */
@Service
public class DashboardService {

    static final int FEED_DAYS = 14;
    static final int FEED_SIZE = 20;

    private final MemberRepository members;
    private final WorkoutSessionRepository sessions;
    private final SetLogRepository sets;
    private final ProgramService programs;
    private final DailyCheckinRepository checkins;
    private final ExerciseLibrary library;

    public DashboardService(MemberRepository members, WorkoutSessionRepository sessions, SetLogRepository sets,
                            ProgramService programs, DailyCheckinRepository checkins, ExerciseLibrary library) {
        this.members = members;
        this.sessions = sessions;
        this.sets = sets;
        this.programs = programs;
        this.checkins = checkins;
        this.library = library;
    }

    public record MemberWeek(UUID id, String name, boolean me, int sessionsDone, Integer sessionsPlanned,
                             int warmupsDone, int cardioDone, int cardioPlanned, int weekStreak, int checkinStreak) {
    }

    public record SharedGoal(int done, int target) {
    }

    public record FeedItem(LocalDate date, UUID memberId, String memberName, boolean me, Wins.Kind kind, String text) {
    }

    public record Dashboard(LocalDate weekStart, List<MemberWeek> members, SharedGoal goal, List<FeedItem> feed) {
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard(UUID memberId) {
        Member me = members.findById(memberId).orElseThrow(() -> new NotFoundException("Member not found"));
        LocalDate today = me.localToday();
        LocalDate monday = today.with(DayOfWeek.MONDAY);
        LocalDate feedFrom = today.minusDays(FEED_DAYS - 1L);
        Map<String, String> names = library.all(me.getHousehold().getId()).stream()
                .collect(Collectors.toMap(Exercise::id, Exercise::name, (a, b) -> a));

        List<MemberWeek> weeks = new ArrayList<>();
        List<FeedItem> feed = new ArrayList<>();
        int done = 0;
        int target = 0;
        for (Member m : members.findByHouseholdIdOrderByCreatedAt(me.getHousehold().getId())) {
            boolean isMe = m.getId().equals(me.getId());
            List<WorkoutSession> finished = sessions.findByMemberIdAndFinishedAtIsNotNullOrderByDateDescFinishedAtDesc(
                    m.getId());
            List<Wins.Session> list = finished.stream()
                    .map(s -> new Wins.Session(s.getId(), s.getDate(), s.getDayName())).toList();
            List<WorkoutSession> week = finished.stream().filter(s -> !s.getDate().isBefore(monday)).toList();
            Integer planned = programs.activeProgram(m.getId()).map(p -> Math.min(7, p.getDays().size())).orElse(null);
            Set<LocalDate> checkinDays = checkins.findByMemberIdAndDateBetweenOrderByDateDesc(m.getId(),
                            today.minusDays(120), today).stream()
                    .filter(c -> c.getSleepHours() != null || c.getSleepQuality() != null)
                    .map(DailyCheckin::getDate).collect(Collectors.toSet());
            Set<LocalDate> creatineDays = checkins.findByMemberIdAndDateBetweenOrderByDateDesc(m.getId(),
                            today.minusDays(120), today).stream()
                    .filter(DailyCheckin::isCreatine).map(DailyCheckin::getDate).collect(Collectors.toSet());

            weeks.add(new MemberWeek(m.getId(), m.getDisplayName(), isMe, week.size(), planned,
                    (int) week.stream().filter(s -> s.getMobilityStatus() != null && s.getMobilityStatus().counts())
                            .count(),
                    (int) week.stream().filter(s -> s.getCardioStatus() != null && s.getCardioStatus().counts()).count(),
                    (int) week.stream().filter(WorkoutSession::isCardioPlanned).count(),
                    Wins.weekStreak(list, planned, today), Wins.streak(checkinDays, today)));
            done += Math.min(week.size(), planned == null ? week.size() : planned);
            target += planned == null ? 0 : planned;

            List<Wins.Win> wins = new ArrayList<>();
            wins.addAll(Wins.sessions(list, feedFrom));
            wins.addAll(Wins.bests(ProgressData.liftSets(sets.datedSets(m.getId(), today.minusDays(365), today)),
                    feedFrom, id -> names.getOrDefault(id, id)));
            wins.addAll(Wins.weeksDone(list, planned, feedFrom));
            if (m.isTakesCreatine()) {
                wins.addAll(Wins.streakMilestones(creatineDays, feedFrom, today, "creatine"));
            }
            wins.addAll(Wins.streakMilestones(checkinDays, feedFrom, today, "check-ins"));
            wins.forEach(w -> feed.add(new FeedItem(w.date(), m.getId(), m.getDisplayName(), isMe, w.kind(), w.text())));
        }
        feed.sort(Comparator.comparing(FeedItem::date).reversed().thenComparing(FeedItem::kind));
        return new Dashboard(monday, weeks, new SharedGoal(done, target),
                feed.subList(0, Math.min(FEED_SIZE, feed.size())));
    }
}
