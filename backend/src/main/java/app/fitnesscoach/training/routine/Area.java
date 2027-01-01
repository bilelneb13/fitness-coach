package app.fitnesscoach.training.routine;

import app.fitnesscoach.training.exercise.Muscle;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** What a session trains, which decides its warm-up and stretches. */
public enum Area {
    UPPER,
    LOWER,
    FULL_BODY,
    CHEST,
    BACK,
    SHOULDERS,
    ARMS;

    /** A side trip into another area below this share doesn't change the routine, such as one curl on leg day. */
    private static final double MAIN_SHARE = 0.75;
    /** One muscle group needs this share of the upper-body work for its own routine, otherwise it is an upper day. */
    private static final double GROUP_SHARE = 0.6;

    /** @param trained the main muscle of each exercise in the session */
    public static Area of(List<Muscle> trained) {
        Map<Area, Integer> count = new EnumMap<>(Area.class);
        for (Muscle m : trained) {
            Area a = groupOf(m);
            if (a != null) {
                count.merge(a, 1, Integer::sum);
            }
        }
        double total = count.values().stream().mapToInt(Integer::intValue).sum();
        if (total == 0) {
            return FULL_BODY;
        }
        int lower = count.getOrDefault(LOWER, 0);
        if (lower / total >= MAIN_SHARE) {
            return LOWER;
        }
        double upper = total - lower;
        if (upper / total < MAIN_SHARE) {
            return FULL_BODY;
        }
        return count.entrySet().stream()
                .filter(e -> e.getKey() != LOWER && e.getValue() / upper >= GROUP_SHARE)
                .map(Map.Entry::getKey)
                .findFirst().orElse(UPPER);
    }

    /** Abs say nothing about the area: they are trained on any day. */
    private static Area groupOf(Muscle m) {
        return switch (m) {
            case CHEST -> CHEST;
            case LATS, UPPER_BACK, LOWER_BACK -> BACK;
            case FRONT_DELTS, SIDE_DELTS, REAR_DELTS -> SHOULDERS;
            case BICEPS, TRICEPS, FOREARMS -> ARMS;
            case QUADS, HAMSTRINGS, GLUTES, ADDUCTORS, CALVES -> LOWER;
            case ABS -> null;
        };
    }
}
