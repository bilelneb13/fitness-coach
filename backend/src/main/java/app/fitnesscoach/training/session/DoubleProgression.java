package app.fitnesscoach.training.session;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Double progression: keep the weight and add reps until every set at that weight reaches the top of the rep range,
 * then add the smallest weight step and start again from the bottom of the range. Each set is compared with the same
 * set last time, so sets at different weights (40, 50, 60 kg) each move up on their own.
 * Deterministic: the coach never guesses the numbers.
 */
public final class DoubleProgression {

    public record LoggedSet(BigDecimal weightKg, int reps) {
    }

    public enum Reason { FIRST_TIME, ADD_REPS, ADD_WEIGHT, TOP_OF_RANGE_NO_STEP }

    /**
     * @param weightKg the heaviest weight to use (the least help when assisted), or null the first time
     * @param weights  the weight to use, set by set. Empty the first time
     * @param reps     the reps to aim for, set by set
     */
    public record Target(BigDecimal weightKg, List<BigDecimal> weights, List<Integer> reps, Reason reason,
                         String advice) {
    }

    private DoubleProgression() {
    }

    public static Target next(int sets, int repMin, int repMax, BigDecimal step, List<LoggedSet> last) {
        if (last == null || last.isEmpty()) {
            return new Target(null, List.of(), repeat(repMin, sets), Reason.FIRST_TIME,
                    "First time: pick a weight you could lift about %d times, and do %s reps with 2–3 left in the tank."
                            .formatted(repMax + 2, range(repMin, repMax)));
        }
        List<LoggedSet> then = last.subList(0, Math.min(sets, last.size()));
        List<BigDecimal> weights = new ArrayList<>();
        List<Integer> reps = new ArrayList<>();
        int up = 0;
        for (int i = 0; i < sets; i++) {
            boolean skipped = i >= then.size();
            BigDecimal weight = then.get(Math.min(i, then.size() - 1)).weightKg();
            boolean sameWeightSkipped = then.size() < sets && weight.compareTo(then.getLast().weightKg()) == 0;
            boolean atTop = !sameWeightSkipped && then.stream().filter(s -> s.weightKg().compareTo(weight) == 0)
                    .allMatch(s -> s.reps() >= repMax);
            if (atTop && step != null && step.signum() > 0) {
                up++;
                weights.add(tidy(weight.add(step)));
                reps.add(repMin);
            } else {
                up += atTop ? 1 : 0;
                weights.add(tidy(weight));
                reps.add(skipped ? repMin : Math.max(repMin, Math.min(repMax, then.get(i).reps() + 1)));
            }
        }
        BigDecimal top = weights.stream().max(BigDecimal::compareTo).orElseThrow();
        boolean oneWeight = weights.stream().allMatch(w -> w.compareTo(top) == 0);
        if (up == sets) {
            if (step == null || step.signum() == 0) {
                return new Target(top, weights, reps, Reason.TOP_OF_RANGE_NO_STEP,
                        "Top of the range on every set. Add load (a belt or a dumbbell) or pick a harder version.");
            }
            return new Target(top, weights, reps, Reason.ADD_WEIGHT,
                    "You hit %d reps on every set: add %s kg%s and start again at %d reps."
                            .formatted(repMax, plain(step), oneWeight ? "" : " to each", repMin));
        }
        if (up > 0 && step != null && step.signum() > 0) {
            return new Target(top, weights, reps, Reason.ADD_REPS,
                    "Add %s kg where you hit %d reps last time. On the other sets, beat it by a rep where you can."
                            .formatted(plain(step), repMax));
        }
        return new Target(top, weights, reps, Reason.ADD_REPS,
                "Same %s as last time. Beat it by a rep where you can, up to %d."
                        .formatted(oneWeight ? "weight" : "weights", repMax));
    }

    /** The same idea when the weight is help: reaching the top of the range takes some of it away. */
    public static Target nextAssisted(int sets, int repMin, int repMax, BigDecimal step, List<LoggedSet> last) {
        Target t = next(sets, repMin, repMax, step,
                last.stream().map(s -> new LoggedSet(s.weightKg().negate(), s.reps())).toList());
        if (t.reason() == Reason.FIRST_TIME) {
            return t;
        }
        BigDecimal help = help(t.weightKg());
        List<BigDecimal> weights = t.weights().stream().map(DoubleProgression::help).toList();
        String advice = switch (t.reason()) {
            case ADD_WEIGHT -> help.signum() == 0 ? "You hit %d reps on every set: try it without help.".formatted(repMax)
                    : "You hit %d reps on every set: take %s kg of help away and start again at %d reps."
                            .formatted(repMax, plain(step), repMin);
            case TOP_OF_RANGE_NO_STEP -> "Top of the range on every set. Use less help next time.";
            default -> t.advice().startsWith("Add")
                    ? "Take %s kg of help away where you hit %d reps last time. On the other sets, beat it by a rep where you can."
                            .formatted(plain(step), repMax)
                    : "Same help as last time. Beat it by a rep where you can, up to %d.".formatted(repMax);
        };
        return new Target(help, weights, t.reps(), t.reason(), advice);
    }

    /** Less than no help is no help. */
    private static BigDecimal help(BigDecimal negative) {
        return negative.negate().max(BigDecimal.ZERO);
    }

    /** The same idea for exercises held for time: the range is in seconds, and a step up is 5 of them. */
    public static Target nextHold(int sets, int minSeconds, int maxSeconds, BigDecimal step, List<LoggedSet> last) {
        Target t = next(sets, minSeconds, maxSeconds, step, last);
        return switch (t.reason()) {
            case FIRST_TIME -> new Target(null, List.of(), t.reps(), t.reason(),
                    "First time: hold for %s seconds, and stop when your form slips.".formatted(range(minSeconds, maxSeconds)));
            case ADD_REPS -> new Target(t.weightKg(), t.weights(),
                    // next() already added one second
                    t.reps().stream().map(s -> s == minSeconds ? s : Math.min(maxSeconds, s + 4)).toList(), t.reason(),
                    t.advice().startsWith("Add")
                            ? "Add %s kg where you held %d seconds last time. Hold the others about 5 seconds longer."
                                    .formatted(plain(step), maxSeconds)
                            : "Hold about 5 seconds longer than last time, up to %d.".formatted(maxSeconds));
            case ADD_WEIGHT -> new Target(t.weightKg(), t.weights(), t.reps(), t.reason(),
                    "You held %d seconds on every set: add %s kg and start again at %d seconds."
                            .formatted(maxSeconds, plain(step), minSeconds));
            case TOP_OF_RANGE_NO_STEP -> t;
        };
    }

    private static List<Integer> repeat(int value, int times) {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < times; i++) {
            list.add(value);
        }
        return list;
    }

    private static String range(int min, int max) {
        return min == max ? String.valueOf(min) : min + "–" + max;
    }

    private static BigDecimal tidy(BigDecimal d) {
        return new BigDecimal(plain(d));
    }

    private static String plain(BigDecimal d) {
        return d.stripTrailingZeros().toPlainString();
    }
}
