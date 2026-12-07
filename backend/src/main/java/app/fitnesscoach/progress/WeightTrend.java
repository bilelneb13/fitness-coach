package app.fitnesscoach.progress;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;

/**
 * The weight trend from best-effort daily weigh-ins. Deterministic and tested; nothing here is AI.
 * <ul>
 *   <li>Trend line: an exponentially smoothed average (10% per day, as in the Hacker's Diet). After a gap of
 *       d days the new weigh-in gets the weight of d missed days, so skipped days don't distort it.</li>
 *   <li>Weekly rate: a least-squares line through the raw weigh-ins of the last 14 days. It needs at least
 *       4 weigh-ins spread over 7 or more days; with fewer the rate is unknown rather than guessed.</li>
 * </ul>
 */
public final class WeightTrend {

    static final double ALPHA = 0.1;
    public static final int RATE_WINDOW_DAYS = 14;
    public static final int MIN_WEIGH_INS = 4;
    public static final int MIN_SPAN_DAYS = 7;

    public record Point(LocalDate date, BigDecimal weightKg, BigDecimal trendKg) {
    }

    /**
     * @param weeklyChangeKg  change per week from the last 14 days, null if not enough weigh-ins
     * @param weeklyChangePct the same as a % of the trend weight
     */
    public record Result(List<Point> points, BigDecimal latestTrendKg, BigDecimal weeklyChangeKg,
                         BigDecimal weeklyChangePct, int weighInsInWindow) {

        public boolean hasRate() {
            return weeklyChangePct != null;
        }
    }

    private WeightTrend() {
    }

    /** @param asOf the last day of the rate window (usually today, or the Sunday of a check-in week) */
    public static Result compute(List<DatedValue> weighIns, LocalDate asOf) {
        List<DatedValue> sorted = weighIns.stream().filter(v -> !v.date().isAfter(asOf))
                .sorted(Comparator.comparing(DatedValue::date)).toList();
        List<Point> points = new ArrayList<>();
        double trend = 0;
        LocalDate last = null;
        for (DatedValue v : sorted) {
            if (last == null) {
                trend = v.value();
            } else {
                long gap = Math.max(1, v.date().toEpochDay() - last.toEpochDay());
                double a = 1 - Math.pow(1 - ALPHA, gap);
                trend += a * (v.value() - trend);
            }
            last = v.date();
            points.add(new Point(v.date(), round(v.value(), 2), round(trend, 2)));
        }

        LocalDate from = asOf.minusDays(RATE_WINDOW_DAYS - 1);
        List<DatedValue> window = sorted.stream().filter(v -> !v.date().isBefore(from)).toList();
        OptionalDouble slope = Regression.slopePerDay(window, MIN_WEIGH_INS, MIN_SPAN_DAYS);
        BigDecimal latest = points.isEmpty() ? null : points.getLast().trendKg();
        BigDecimal weeklyKg = null;
        BigDecimal weeklyPct = null;
        if (slope.isPresent() && latest != null) {
            double perWeek = slope.getAsDouble() * 7;
            weeklyKg = round(perWeek, 2);
            weeklyPct = round(perWeek / latest.doubleValue() * 100, 2);
        }
        return new Result(points, latest, weeklyKg, weeklyPct, window.size());
    }

    static BigDecimal round(double v, int scale) {
        return BigDecimal.valueOf(v).setScale(scale, RoundingMode.HALF_UP);
    }
}
