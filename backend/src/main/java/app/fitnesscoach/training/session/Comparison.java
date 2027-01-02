package app.fitnesscoach.training.session;

import app.fitnesscoach.training.session.SessionViews.SetView;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.ToDoubleFunction;

/**
 * Compares an exercise with an earlier session on the same machine. A record on every set is rare once you are
 * trained, so getting better in any one way counts, as long as strength didn't clearly drop.
 */
public final class Comparison {

    /** Strength moves by a few percent from day to day, so a smaller change says nothing. */
    static final double NOISE = 0.04;
    /** The one-rep max formula is not reliable above this many reps. */
    private static final int MAX_FORMULA_REPS = 12;
    private static final double LESS_TIME = 0.10;
    private static final int MIN_SECONDS_SAVED = 30;
    /** Sets logged closer together than this were typed in afterwards, so their times say nothing. */
    private static final int SHORTEST_GAP = 15;
    private static final int LONGEST_GAP = 1800;

    public record Done(SetView set, Instant loggedAt) {
    }

    public enum Verdict { BETTER, SAME, MIXED, LOWER }

    public enum Kind { STRENGTH, TOP_WEIGHT, TOTAL_REPS, TOTAL_HOLD, TOTAL_WEIGHT, AVERAGE_REST, TIME }

    public enum Change { BETTER, SAME, LOWER }

    /** @param change null for the rest, which is neither good nor bad by itself */
    public record Metric(Kind kind, BigDecimal before, BigDecimal now, Change change) {
    }

    public record Result(Verdict verdict, String headline, String detail, List<Metric> metrics) {
    }

    private Comparison() {
    }

    /**
     * Both lists hold the working sets of one exercise, in order.
     *
     * @param loadIsExternal false for bodyweight exercises, where the weight is only what was added
     * @param assisted       true when the weight is help, so less of it is better
     */
    public static Result compare(List<Done> before, List<Done> now, boolean loadIsExternal, boolean assisted) {
        Side b = new Side(before, now, loadIsExternal, assisted);
        Side n = new Side(now, before, loadIsExternal, assisted);
        List<Metric> metrics = new ArrayList<>();

        Change load;
        if (b.strength != null && n.strength != null) {
            load = change(b.strength, n.strength, NOISE);
            metrics.add(metric(Kind.STRENGTH, b.strength, n.strength, 1, load));
        } else {
            double scale = Math.abs(b.top);
            load = Math.abs(n.top - b.top) < 0.01 ? Change.SAME : n.top > b.top ? Change.BETTER
                    : scale > 0 && (b.top - n.top) / scale < NOISE ? Change.SAME : Change.LOWER;
            if (b.top != 0 || n.top != 0) {
                double sign = assisted ? -1 : 1;
                metrics.add(metric(Kind.TOP_WEIGHT, b.top * sign, n.top * sign, 2, load));
            }
        }

        Change amount = change(b.amount, n.amount, 0);
        metrics.add(metric(b.holds && n.holds ? Kind.TOTAL_HOLD : Kind.TOTAL_REPS, b.amount, n.amount, 0, amount));
        Change volume = null;
        if (b.volume != null && n.volume != null) {
            volume = change(b.volume, n.volume, 0.01);
            metrics.add(metric(Kind.TOTAL_WEIGHT, b.volume, n.volume, 0, volume));
        }
        if (b.rest != null && n.rest != null) {
            metrics.add(metric(Kind.AVERAGE_REST, b.rest, n.rest, 0, null));
        }
        boolean sameWork = amount != Change.LOWER && volume != Change.LOWER && load != Change.LOWER;
        Change time = null;
        if (b.seconds != null && n.seconds != null) {
            double saved = b.seconds - n.seconds;
            boolean clear = Math.abs(saved) >= Math.max(MIN_SECONDS_SAVED, b.seconds * LESS_TIME);
            // Finishing sooner is only better when the work is the same, and slower is never worse by itself.
            time = clear && saved > 0 && sameWork ? Change.BETTER : clear ? null : Change.SAME;
            metrics.add(metric(Kind.TIME, b.seconds, n.seconds, 0, time));
        }
        boolean easier = sameWork && b.left != null && n.left != null && n.left - b.left >= 1;

        String gain = load == Change.BETTER ? (b.strength != null && n.strength != null
                        ? "You got stronger: the most you could lift once went up."
                        : assisted ? "You needed less help." : "You used more weight.")
                : amount == Change.BETTER ? gained(b, n)
                : volume == Change.BETTER ? "You moved more weight in total."
                : time == Change.BETTER ? "No new record, but you did the same work in about %s less."
                        .formatted(minutes(b.seconds - n.seconds))
                : easier ? "Same work, but it was easier: you had more reps left."
                : null;
        if (load == Change.LOWER) {
            return amount == Change.BETTER
                    ? new Result(Verdict.MIXED, "Lighter, with more reps",
                            "That is a different kind of set, so it's neither a step up nor a step back.", metrics)
                    : new Result(Verdict.LOWER, "Lower than last time",
                            "One workout says little. Sleep, food and rest all move it.", metrics);
        }
        if (gain != null) {
            return new Result(Verdict.BETTER, "Better than last time", gain, metrics);
        }
        if (amount == Change.LOWER) {
            return now.size() < before.size()
                    ? new Result(Verdict.LOWER, "Fewer sets than last time", "Your strength held, you just did less.", metrics)
                    : new Result(Verdict.LOWER, "Slightly lower than last time",
                            "Your strength held, with fewer reps in total.", metrics);
        }
        return new Result(Verdict.SAME, "Same as last time", "Holding your level is normal between steps up.", metrics);
    }

    private static String gained(Side b, Side n) {
        int more = (int) Math.round(n.amount - b.amount);
        String what = b.holds && n.holds ? "second" : "rep";
        return "You did %d more %s%s in total.".formatted(more, what, more == 1 ? "" : "s");
    }

    private static String minutes(double seconds) {
        long m = Math.round(seconds / 60);
        return m < 1 ? Math.round(seconds) + " seconds" : m == 1 ? "1 minute" : m + " minutes";
    }

    private static Change change(double before, double now, double noise) {
        if (before == 0) {
            return now > 0 ? Change.BETTER : Change.SAME;
        }
        double ratio = (now - before) / before;
        return Math.abs(now - before) < 0.001 || Math.abs(ratio) < noise ? Change.SAME
                : ratio > 0 ? Change.BETTER : Change.LOWER;
    }

    private static Metric metric(Kind kind, double before, double now, int scale, Change change) {
        return new Metric(kind, round(before, scale), round(now, scale), change);
    }

    private static BigDecimal round(double v, int scale) {
        return new BigDecimal(BigDecimal.valueOf(v).setScale(scale, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString());
    }

    private static int sides(SetView s) {
        return s.sides() == Sides.BOTH ? 1 : 2;
    }

    /** Weight times reps, with both sides and every drop. */
    static double weight(SetView s) {
        double drops = s.drops().stream().mapToDouble(d -> d.weightKg().doubleValue() * d.reps() * sides(s)).sum();
        int main = s.otherSideReps() != null ? s.reps() + s.otherSideReps() : s.reps() * sides(s);
        return s.weightKg().doubleValue() * main + drops;
    }

    /** The numbers of one of the two sessions. What one side doesn't know is left out on both. */
    private static final class Side {
        final Double strength;
        final double top;
        final boolean holds;
        final double amount;
        final Double volume;
        final Double rest;
        final Double seconds;
        final Double left;

        Side(List<Done> own, List<Done> other, boolean loadIsExternal, boolean assisted) {
            List<SetView> sets = own.stream().map(Done::set).toList();
            List<SetView> others = other.stream().map(Done::set).toList();
            // Reps left only count when both sessions noted them on every set.
            boolean leftKnown = sets.stream().allMatch(s -> s.rir() != null) && others.stream().allMatch(s -> s.rir() != null);
            holds = sets.stream().allMatch(s -> s.holdSeconds() != null);
            strength = !loadIsExternal || assisted ? null : sets.stream()
                    .filter(s -> s.holdSeconds() == null && s.weightKg().signum() > 0 && weakerSide(s) <= MAX_FORMULA_REPS)
                    .map(s -> oneRepMax(s, leftKnown)).max(Double::compareTo).orElse(null);
            top = sets.stream().mapToDouble(s -> s.weightKg().doubleValue() * (assisted ? -1 : 1)).max().orElse(0);
            amount = sets.stream().mapToDouble(s -> holds ? s.holdSeconds() * sides(s) : reps(s)).sum();
            volume = !loadIsExternal || assisted || sets.stream().anyMatch(s -> s.holdSeconds() != null || s.weightKg().signum() <= 0)
                    ? null : sets.stream().mapToDouble(Comparison::weight).sum();
            left = leftKnown ? average(sets, s -> Math.min(3, s.rir())) : null;
            // The rest before the first set belongs to the exercise before.
            List<SetView> later = sets.stream().skip(1).toList();
            rest = later.isEmpty() || later.stream().anyMatch(s -> s.restSeconds() == null) ? null
                    : average(later, SetView::restSeconds);
            seconds = duration(own);
        }

        private static double average(List<SetView> sets, ToDoubleFunction<SetView> f) {
            return sets.stream().mapToDouble(f).average().orElse(0);
        }

        private static double oneRepMax(SetView s, boolean leftKnown) {
            int reps = weakerSide(s) + (leftKnown ? Math.min(3, s.rir()) : 0);
            return s.weightKg().doubleValue() * (reps <= 1 ? reps : 1 + reps / 30.0);
        }

        private static int weakerSide(SetView s) {
            return s.otherSideReps() == null ? s.reps() : Math.min(s.reps(), s.otherSideReps());
        }

        private static int reps(SetView s) {
            int main = s.otherSideReps() != null ? s.reps() + s.otherSideReps() : s.reps() * sides(s);
            return main + s.drops().stream().mapToInt(d -> d.reps() * sides(s)).sum();
        }

        /** From the first set to the last, rest included. Null when the sets were not logged as they were done. */
        private static Double duration(List<Done> own) {
            if (own.size() < 2 || own.stream().map(Done::loggedAt).anyMatch(Objects::isNull)) {
                return null;
            }
            for (int i = 1; i < own.size(); i++) {
                long gap = Duration.between(own.get(i - 1).loggedAt(), own.get(i).loggedAt()).toSeconds();
                if (gap < SHORTEST_GAP || gap > LONGEST_GAP) {
                    return null;
                }
            }
            return (double) Duration.between(own.getFirst().loggedAt(), own.getLast().loggedAt()).toSeconds();
        }
    }
}
