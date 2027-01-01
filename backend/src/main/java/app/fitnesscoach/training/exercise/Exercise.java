package app.fitnesscoach.training.exercise;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Set;

/**
 * An exercise from the library: built in (see {@link ExerciseCatalog}) or custom to a household.
 *
 * @param part    the part of the primary muscle it emphasises, or null when it trains the whole muscle
 * @param photo   whether the app has photos of the start and the end of the movement, named after the id
 * @param aliases other names people write for it, used when importing a program from text
 */
public record Exercise(
        String id,
        String name,
        Muscle primaryMuscle,
        MusclePart part,
        List<Muscle> secondaryMuscles,
        MovementPattern pattern,
        Equipment equipment,
        boolean compound,
        boolean custom,
        boolean photo,
        List<String> aliases) {

    /** Held for time, so a rep range in a program is a range of seconds. */
    private static final Set<String> TIMED = Set.of("plank", "side-plank", "copenhagen-plank", "hollow-hold", "wall-sit",
            "dead-hang", "plate-pinch");

    /** Exercises where the weight is help from a machine, so less of it is harder. */
    private static final Set<String> ASSISTED = Set.of("assisted-pull-up", "band-assisted-pull-up");

    public boolean assisted() {
        return ASSISTED.contains(id);
    }

    /** Measured in seconds, so its rep range in a program is a range of seconds. */
    @JsonProperty
    public boolean timed() {
        return TIMED.contains(id);
    }

    public boolean works(Muscle muscle) {
        return primaryMuscle == muscle || secondaryMuscles.contains(muscle);
    }
}
