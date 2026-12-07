package app.fitnesscoach.progress;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Sleep from the morning check-in. A poor night is under 6 hours or rated 1-2 out of 5, the same rule the
 * training tab uses for its "lighter session" nudge.
 */
public final class SleepSummary {

    public static final BigDecimal SHORT_NIGHT_HOURS = new BigDecimal("6");

    public record Night(LocalDate date, BigDecimal hours, Integer quality) {
        public boolean poor() {
            boolean shortNight = hours != null && hours.compareTo(SHORT_NIGHT_HOURS) < 0;
            boolean bad = quality != null && quality <= 2;
            return shortNight || bad;
        }

        boolean logged() {
            return hours != null || quality != null;
        }
    }

    /** Averages over the 7 days ending on {@code asOf}, and the 7 before for comparison. */
    public record Result(List<Night> nights, BigDecimal avgHours7, BigDecimal avgQuality7, int poorNights7,
                         int nightsLogged7, BigDecimal avgHoursPrevious7) {
    }

    private SleepSummary() {
    }

    public static Result compute(List<Night> nights, LocalDate asOf) {
        List<Night> logged = nights.stream().filter(Night::logged).filter(n -> !n.date().isAfter(asOf))
                .sorted(Comparator.comparing(Night::date)).toList();
        List<Night> week = between(logged, asOf.minusDays(6), asOf);
        List<Night> before = between(logged, asOf.minusDays(13), asOf.minusDays(7));
        return new Result(logged, avgHours(week), avgQuality(week), (int) week.stream().filter(Night::poor).count(),
                week.size(), avgHours(before));
    }

    private static List<Night> between(List<Night> nights, LocalDate from, LocalDate to) {
        return nights.stream().filter(n -> !n.date().isBefore(from) && !n.date().isAfter(to)).toList();
    }

    private static BigDecimal avgHours(List<Night> nights) {
        var hours = nights.stream().map(Night::hours).filter(Objects::nonNull).mapToDouble(BigDecimal::doubleValue)
                .average();
        return hours.isPresent() ? WeightTrend.round(hours.getAsDouble(), 1) : null;
    }

    private static BigDecimal avgQuality(List<Night> nights) {
        var q = nights.stream().map(Night::quality).filter(Objects::nonNull).mapToInt(Integer::intValue).average();
        return q.isPresent() ? WeightTrend.round(q.getAsDouble(), 1) : null;
    }
}
