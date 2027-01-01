package app.fitnesscoach.household;

import app.fitnesscoach.progress.StrengthTrend;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

/**
 * The household's wins: completion and personal bests only, never body data. Deterministic and tested.
 */
public final class Wins {

    public static final int[] STREAK_MILESTONES = {7, 14, 30, 60, 100};

    public enum Kind { SESSION, BEST, WEEK_DONE, STREAK }

    public record Win(LocalDate date, Kind kind, String text) {
    }

    public record Session(UUID id, LocalDate date, String dayName) {
    }

    private Wins() {
    }

    /** "Finished Upper A" for each session from {@code from} on. */
    public static List<Win> sessions(List<Session> finished, LocalDate from) {
        return finished.stream().filter(s -> !s.date().isBefore(from))
                .map(s -> new Win(s.date(), Kind.SESSION, "finished " + s.dayName())).toList();
    }

    /**
     * New personal bests (estimated 1RM above every earlier session of that lift) from {@code from} on. The first
     * session of a lift sets the bar and is not a win.
     */
    public static List<Win> bests(List<StrengthTrend.LiftSet> sets, LocalDate from, Function<String, String> names) {
        Map<String, List<StrengthTrend.LiftSet>> byLift = new HashMap<>();
        sets.forEach(s -> byLift.computeIfAbsent(s.key(), k -> new ArrayList<>()).add(s));
        List<Win> out = new ArrayList<>();
        byLift.forEach((key, liftSets) -> {
            String lift = liftSets.getFirst().exerciseId();
            BigDecimal best = null;
            for (StrengthTrend.Point p : StrengthTrend.sessionBests(liftSets)) {
                if (best != null && p.e1rmKg().compareTo(best) > 0 && !p.date().isBefore(from)) {
                    out.add(new Win(p.date(), Kind.BEST, "set a new best on " + names.apply(lift)));
                }
                if (best == null || p.e1rmKg().compareTo(best) > 0) {
                    best = p.e1rmKg();
                }
            }
        });
        return out;
    }

    /** "4/4 sessions this week" on the day the week's target was reached. */
    public static List<Win> weeksDone(List<Session> finished, Integer planned, LocalDate from) {
        if (planned == null || planned <= 0) {
            return List.of();
        }
        Map<LocalDate, List<Session>> byWeek = new HashMap<>();
        finished.forEach(s -> byWeek.computeIfAbsent(s.date().with(DayOfWeek.MONDAY), k -> new ArrayList<>()).add(s));
        List<Win> out = new ArrayList<>();
        byWeek.forEach((week, list) -> {
            List<Session> sorted = list.stream().sorted(Comparator.comparing(Session::date)).toList();
            if (sorted.size() >= planned) {
                LocalDate reached = sorted.get(planned - 1).date();
                if (!reached.isBefore(from)) {
                    out.add(new Win(reached, Kind.WEEK_DONE, "hit %d/%d sessions this week".formatted(planned, planned)));
                }
            }
        });
        return out;
    }

    /** Days in a row ending today (or yesterday, if today isn't logged yet). */
    public static int streak(Set<LocalDate> days, LocalDate today) {
        LocalDate d = days.contains(today) ? today : today.minusDays(1);
        int n = 0;
        while (days.contains(d)) {
            n++;
            d = d.minusDays(1);
        }
        return n;
    }

    /** Streak milestones reached since {@code from}: "7 days of creatine in a row". */
    public static List<Win> streakMilestones(Set<LocalDate> days, LocalDate from, LocalDate today, String what) {
        List<Win> out = new ArrayList<>();
        for (LocalDate d = from; !d.isAfter(today); d = d.plusDays(1)) {
            if (!days.contains(d)) {
                continue;
            }
            int run = 0;
            LocalDate x = d;
            while (days.contains(x)) {
                run++;
                x = x.minusDays(1);
            }
            for (int m : STREAK_MILESTONES) {
                if (run == m) {
                    out.add(new Win(d, Kind.STREAK, "reached %d days of %s in a row".formatted(m, what)));
                }
            }
        }
        return out;
    }

    /** Full weeks in a row, before the current one, in which the planned number of sessions was done. */
    public static int weekStreak(List<Session> finished, Integer planned, LocalDate today) {
        if (planned == null || planned <= 0) {
            return 0;
        }
        Map<LocalDate, Integer> counts = new HashMap<>();
        finished.forEach(s -> counts.merge(s.date().with(DayOfWeek.MONDAY), 1, Integer::sum));
        LocalDate week = today.with(DayOfWeek.MONDAY).minusWeeks(1);
        int n = 0;
        while (counts.getOrDefault(week, 0) >= planned) {
            n++;
            week = week.minusWeeks(1);
        }
        if (counts.getOrDefault(today.with(DayOfWeek.MONDAY), 0) >= planned) {
            n++;
        }
        return n;
    }
}
