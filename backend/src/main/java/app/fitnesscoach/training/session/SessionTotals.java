package app.fitnesscoach.training.session;

import app.fitnesscoach.training.exercise.Equipment;
import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.session.SessionViews.SetView;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** What a finished session came to: the weight moved and the new bests. */
public final class SessionTotals {

    /** The one-rep max formula is not reliable above this many reps. */
    private static final int MAX_FORMULA_REPS = 12;

    /** Done with one dumbbell, or one arm at a time. In every other dumbbell exercise both hands hold one. */
    private static final Set<String> ONE_DUMBBELL = Set.of("goblet-squat", "sumo-squat", "dumbbell-pullover",
            "svend-press", "dumbbell-overhead-extension", "seated-overhead-extension", "one-arm-overhead-dumbbell-extension",
            "weighted-crunch", "dumbbell-hip-thrust", "dumbbell-side-bend", "suitcase-carry", "dumbbell-row",
            "one-arm-dumbbell-press", "one-arm-shoulder-press", "one-arm-lateral-raise", "concentration-curl",
            "dumbbell-preacher-curl", "preacher-hammer-curl", "one-leg-romanian-deadlift", "dumbbell-seated-calf-raise");

    private SessionTotals() {
    }

    /**
     * Weight times reps over the working sets. Bodyweight, help and timed holds count as nothing, because the load
     * isn't known. Dumbbells are logged per hand, so a pair counts twice.
     */
    public static double weightMoved(Exercise e, List<SetView> sets) {
        if (!loadIsKnown(e)) {
            return 0;
        }
        boolean pair = e.equipment() == Equipment.DUMBBELL && !ONE_DUMBBELL.contains(e.id());
        return sets.stream().filter(s -> s.type() != SetType.WARM_UP && s.holdSeconds() == null)
                .mapToDouble(s -> Comparison.weight(s) * (pair && s.sides() == Sides.BOTH ? 2 : 1)).sum();
    }

    /**
     * The set that beat every earlier session by estimated one-rep max, or null. The first session sets the bar and is
     * not a best. Only sets on the same machine, and done the same way (both sides or one), are compared.
     */
    public static UUID newBest(Exercise e, List<SetView> today, List<SetView> earlier) {
        if (!loadIsKnown(e)) {
            return null;
        }
        UUID best = null;
        BigDecimal bar = null;
        for (SetView s : today) {
            BigDecimal now = estimate(s);
            if (now.signum() <= 0 || (bar != null && now.compareTo(bar) <= 0)) {
                continue;
            }
            BigDecimal before = earlier.stream()
                    .filter(x -> Objects.equals(x.machineId(), s.machineId())
                            && (x.sides() == Sides.BOTH) == (s.sides() == Sides.BOTH))
                    .map(SessionTotals::estimate).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            if (before.signum() > 0 && now.compareTo(before) > 0) {
                best = s.id();
                bar = now;
            }
        }
        return best;
    }

    private static boolean loadIsKnown(Exercise e) {
        return e.equipment() != Equipment.BODYWEIGHT && !e.assisted();
    }

    /** Zero for a set that says nothing about strength. */
    private static BigDecimal estimate(SetView s) {
        int reps = s.otherSideReps() == null ? s.reps() : Math.min(s.reps(), s.otherSideReps());
        return s.type() == SetType.WARM_UP || s.holdSeconds() != null || s.weightKg().signum() <= 0
                || reps > MAX_FORMULA_REPS ? BigDecimal.ZERO : SessionService.estimatedOneRepMax(s.weightKg(), reps);
    }
}
