package app.fitnesscoach.progress;

import app.fitnesscoach.training.session.SessionService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.UUID;

/**
 * Estimated strength per lift from the workout log. Each session's best set becomes an estimated one-rep max
 * (Epley, sets of 12 reps or fewer, where the formula holds up). The 4-week change is a line through the
 * last 4 weeks of sessions, so one bad day doesn't read as a loss.
 */
public final class StrengthTrend {

    public static final int MAX_REPS_FOR_ESTIMATE = 12;
    public static final int WINDOW_DAYS = 28;
    /** Below this change in 4 weeks a lift counts as holding, not moving. */
    static final double UP_PCT = 1.5;
    static final double DOWN_PCT = -2.5;

    public enum Direction { UP, HOLDING, DOWN, UNKNOWN }

    /**
     * One logged set with its session's date.
     *
     * @param variant what makes it comparable: the machine, and whether one side works at a time
     */
    public record LiftSet(LocalDate date, UUID sessionId, String exerciseId, String variant, BigDecimal weightKg,
                          int reps) {

        public LiftSet(LocalDate date, UUID sessionId, String exerciseId, BigDecimal weightKg, int reps) {
            this(date, sessionId, exerciseId, "", weightKg, reps);
        }

        /** Only sets with the same key can be compared. */
        public String key() {
            return exerciseId + "|" + variant;
        }
    }

    public record Point(LocalDate date, BigDecimal e1rmKg) {
    }

    public record Lift(String exerciseId, List<Point> points, BigDecimal bestKg, BigDecimal recentBestKg,
                       BigDecimal change4wPct, Direction direction, BigDecimal referenceKg, boolean backToReference) {
    }

    private StrengthTrend() {
    }

    /** Best estimate per session for one exercise, oldest first. */
    public static List<Point> sessionBests(List<LiftSet> sets) {
        Map<UUID, Point> best = new LinkedHashMap<>();
        for (LiftSet s : sets) {
            if (s.reps() < 1 || s.reps() > MAX_REPS_FOR_ESTIMATE || s.weightKg().signum() <= 0) {
                continue;
            }
            BigDecimal e = SessionService.estimatedOneRepMax(s.weightKg(), s.reps());
            best.merge(s.sessionId(), new Point(s.date(), e),
                    (a, b) -> a.e1rmKg().compareTo(b.e1rmKg()) >= 0 ? a : b);
        }
        List<Point> out = new ArrayList<>(best.values());
        out.sort(Comparator.comparing(Point::date));
        return out;
    }

    /**
     * Follows the lift as it was last done: the same number on another machine is not the same load.
     *
     * @param referenceKg the owner's best before a break, or null
     */
    public static Lift compute(String exerciseId, List<LiftSet> sets, LocalDate asOf, BigDecimal referenceKg) {
        List<Point> points = sessionBests(sameVersion(sets, exerciseId));
        BigDecimal best = points.stream().map(Point::e1rmKg).max(BigDecimal::compareTo).orElse(null);
        LocalDate from = asOf.minusDays(WINDOW_DAYS - 1);
        List<Point> window = points.stream().filter(p -> !p.date().isBefore(from) && !p.date().isAfter(asOf)).toList();
        BigDecimal recent = window.stream().map(Point::e1rmKg).max(BigDecimal::compareTo).orElse(null);

        BigDecimal changePct = null;
        Direction direction = Direction.UNKNOWN;
        List<DatedValue> values = window.stream().map(p -> new DatedValue(p.date(), p.e1rmKg().doubleValue())).toList();
        var line = Regression.fit(values);
        OptionalDouble slope = Regression.slopePerDay(values, 3, 10);
        if (slope.isPresent() && line.isPresent()) {
            double start = line.get().at(values.getFirst().date());
            if (start > 0) {
                double pct = slope.getAsDouble() * WINDOW_DAYS / start * 100;
                changePct = WeightTrend.round(pct, 1);
                direction = pct >= UP_PCT ? Direction.UP : pct <= DOWN_PCT ? Direction.DOWN : Direction.HOLDING;
            }
        }
        boolean back = referenceKg != null && recent != null && recent.compareTo(referenceKg) >= 0;
        return new Lift(exerciseId, points, best, recent, changePct, direction, referenceKg, back);
    }

    private static List<LiftSet> sameVersion(List<LiftSet> sets, String exerciseId) {
        List<LiftSet> lift = sets.stream().filter(s -> s.exerciseId().equals(exerciseId)).toList();
        String latest = lift.stream().max(Comparator.comparing(LiftSet::date)).map(LiftSet::key).orElse("");
        return lift.stream().filter(s -> s.key().equals(latest)).toList();
    }
}
