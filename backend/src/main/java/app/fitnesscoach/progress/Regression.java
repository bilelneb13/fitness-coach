package app.fitnesscoach.progress;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;

/** Least-squares line through dated values. Copes with gaps because it uses real dates, not positions. */
public final class Regression {

    private Regression() {
    }

    public record Line(double slopePerDay, double intercept, long originEpochDay) {
        public double at(LocalDate date) {
            return intercept + slopePerDay * (date.toEpochDay() - originEpochDay);
        }
    }

    /** The fitted line, or empty with fewer than two distinct days. */
    public static Optional<Line> fit(List<DatedValue> values) {
        if (values.size() < 2) {
            return Optional.empty();
        }
        long origin = values.getFirst().date().toEpochDay();
        double n = values.size();
        double sx = 0;
        double sy = 0;
        for (DatedValue v : values) {
            sx += v.date().toEpochDay() - origin;
            sy += v.value();
        }
        double mx = sx / n;
        double my = sy / n;
        double num = 0;
        double den = 0;
        for (DatedValue v : values) {
            double dx = v.date().toEpochDay() - origin - mx;
            num += dx * (v.value() - my);
            den += dx * dx;
        }
        if (den == 0) {
            return Optional.empty();
        }
        double slope = num / den;
        return Optional.of(new Line(slope, my - slope * mx, origin));
    }

    /** Slope per day, or empty if the values span fewer than {@code minSpanDays} or number fewer than {@code minCount}. */
    public static OptionalDouble slopePerDay(List<DatedValue> values, int minCount, int minSpanDays) {
        if (values.size() < minCount) {
            return OptionalDouble.empty();
        }
        long span = ChronoUnit.DAYS.between(values.getFirst().date(), values.getLast().date());
        if (span < minSpanDays) {
            return OptionalDouble.empty();
        }
        return fit(values).map(l -> OptionalDouble.of(l.slopePerDay())).orElse(OptionalDouble.empty());
    }
}
