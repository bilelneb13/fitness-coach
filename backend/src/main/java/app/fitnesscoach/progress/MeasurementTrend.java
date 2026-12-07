package app.fitnesscoach.progress;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;

/**
 * Weekly tape measurements (waist, hips). The change over 4 weeks comes from a line through the entries of the
 * last 5 weeks, so one sloppy measurement moves it less. Needs 2 entries at least 14 days apart.
 */
public final class MeasurementTrend {

    public static final int WINDOW_DAYS = 35;

    public record Result(List<DatedValue> points, BigDecimal latestCm, BigDecimal change4wCm) {
    }

    private MeasurementTrend() {
    }

    public static Result compute(List<DatedValue> entries, LocalDate asOf) {
        List<DatedValue> sorted = entries.stream().filter(v -> !v.date().isAfter(asOf))
                .sorted(Comparator.comparing(DatedValue::date)).toList();
        LocalDate from = asOf.minusDays(WINDOW_DAYS - 1);
        List<DatedValue> window = sorted.stream().filter(v -> !v.date().isBefore(from)).toList();
        OptionalDouble slope = Regression.slopePerDay(window, 2, 14);
        return new Result(sorted, sorted.isEmpty() ? null : WeightTrend.round(sorted.getLast().value(), 1),
                slope.isPresent() ? WeightTrend.round(slope.getAsDouble() * 28, 1) : null);
    }
}
