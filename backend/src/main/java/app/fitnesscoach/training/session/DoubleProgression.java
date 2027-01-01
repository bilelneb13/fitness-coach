package app.fitnesscoach.training.session;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Double progression: keep the weight and add reps until every set reaches the top of the rep range,
 * then add the smallest weight step and start again from the bottom of the range.
 * Deterministic: the coach never guesses the numbers.
 */
public final class DoubleProgression {

    public record LoggedSet(BigDecimal weightKg, int reps) {
    }

    public enum Reason { FIRST_TIME, ADD_REPS, ADD_WEIGHT, TOP_OF_RANGE_NO_STEP }

    /**
     * @param weightKg the weight to use, or null the first time
     * @param reps     the reps to aim for, set by set
     */
    public record Target(BigDecimal weightKg, List<Integer> reps, Reason reason, String advice) {
    }

    private DoubleProgression() {
    }

    public static Target next(int sets, int repMin, int repMax, BigDecimal step, List<LoggedSet> last) {
        if (last == null || last.isEmpty()) {
            return new Target(null, repeat(repMin, sets), Reason.FIRST_TIME,
                    "First time: pick a weight you could lift about %d times, and do %s reps with 2–3 left in the tank."
                            .formatted(repMax + 2, range(repMin, repMax)));
        }
        BigDecimal top = last.stream().map(LoggedSet::weightKg).max(BigDecimal::compareTo).orElseThrow();
        List<Integer> working = last.stream()
                .filter(s -> s.weightKg().compareTo(top) == 0)
                .map(LoggedSet::reps)
                .toList();
        boolean allAtTop = working.size() >= sets && working.stream().limit(sets).allMatch(r -> r >= repMax);

        if (allAtTop) {
            if (step == null || step.signum() == 0) {
                return new Target(top, repeat(repMax, sets), Reason.TOP_OF_RANGE_NO_STEP,
                        "Top of the range on every set. Add load (a belt or a dumbbell) or pick a harder version.");
            }
            BigDecimal next = top.add(step).stripTrailingZeros();
            return new Target(next, repeat(repMin, sets), Reason.ADD_WEIGHT,
                    "You hit %d reps on every set: add %s kg and start again at %d reps."
                            .formatted(repMax, plain(step), repMin));
        }
        List<Integer> targets = new ArrayList<>();
        for (int i = 0; i < sets; i++) {
            int lastReps = i < working.size() ? working.get(i) : repMin - 1;
            targets.add(Math.max(repMin, Math.min(repMax, lastReps + 1)));
        }
        return new Target(top.stripTrailingZeros(), targets, Reason.ADD_REPS,
                "Same weight as last time. Beat it by a rep where you can, up to %d.".formatted(repMax));
    }

    /** The same idea when the weight is help: reaching the top of the range takes some of it away. */
    public static Target nextAssisted(int sets, int repMin, int repMax, BigDecimal step, List<LoggedSet> last) {
        Target t = next(sets, repMin, repMax, step,
                last.stream().map(s -> new LoggedSet(s.weightKg().negate(), s.reps())).toList());
        BigDecimal help = t.weightKg().negate().max(BigDecimal.ZERO);
        return switch (t.reason()) {
            case ADD_WEIGHT -> new Target(help, t.reps(), t.reason(),
                    help.signum() == 0 ? "You hit %d reps on every set: try it without help.".formatted(repMax)
                            : "You hit %d reps on every set: take %s kg of help away and start again at %d reps."
                                    .formatted(repMax, plain(step), repMin));
            case TOP_OF_RANGE_NO_STEP -> new Target(help, t.reps(), t.reason(),
                    "Top of the range on every set. Use less help next time.");
            case ADD_REPS -> new Target(help, t.reps(), t.reason(),
                    "Same help as last time. Beat it by a rep where you can, up to %d.".formatted(repMax));
            case FIRST_TIME -> t;
        };
    }

    /** The same idea for exercises held for time: the range is in seconds, and a step up is 5 of them. */
    public static Target nextHold(int sets, int minSeconds, int maxSeconds, BigDecimal step, List<LoggedSet> last) {
        Target t = next(sets, minSeconds, maxSeconds, step, last);
        return switch (t.reason()) {
            case FIRST_TIME -> new Target(null, t.reps(), t.reason(),
                    "First time: hold for %s seconds, and stop when your form slips.".formatted(range(minSeconds, maxSeconds)));
            case ADD_REPS -> new Target(t.weightKg(),
                    // next() already added one second
                    t.reps().stream().map(s -> s == minSeconds ? s : Math.min(maxSeconds, s + 4)).toList(), t.reason(),
                    "Hold about 5 seconds longer than last time, up to %d.".formatted(maxSeconds));
            case ADD_WEIGHT -> new Target(t.weightKg(), t.reps(), t.reason(),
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

    private static String plain(BigDecimal d) {
        return d.stripTrailingZeros().toPlainString();
    }
}
