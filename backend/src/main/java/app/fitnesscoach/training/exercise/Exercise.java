package app.fitnesscoach.training.exercise;

import java.util.List;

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

    public boolean works(Muscle muscle) {
        return primaryMuscle == muscle || secondaryMuscles.contains(muscle);
    }
}
