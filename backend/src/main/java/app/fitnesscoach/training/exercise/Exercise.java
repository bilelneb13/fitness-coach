package app.fitnesscoach.training.exercise;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Set;

/**
 * An exercise from the library: built in (see {@link ExerciseCatalog}) or custom to a household.
 *
 * @param aliases other names people write for it, used when importing a program from text
 */
public record Exercise(
        String id,
        String name,
        Muscle primaryMuscle,
        List<Muscle> secondaryMuscles,
        MovementPattern pattern,
        Equipment equipment,
        boolean compound,
        boolean custom,
        List<String> aliases) {

    /** Built-in exercises without a photo of their own. Another exercise's photo would show the wrong machine. */
    private static final Set<String> NO_PHOTO = Set.of("machine-lateral-raise", "machine-hip-thrust");

    /** Whether the app has photos of the start and the end of the movement, named after the id. */
    @JsonProperty
    public boolean photo() {
        return !custom && !NO_PHOTO.contains(id);
    }

    /** Measured in seconds, so its rep range in a program is a range of seconds. */
    public boolean timed() {
        return "plank".equals(id);
    }

    public boolean works(Muscle muscle) {
        return primaryMuscle == muscle || secondaryMuscles.contains(muscle);
    }
}
