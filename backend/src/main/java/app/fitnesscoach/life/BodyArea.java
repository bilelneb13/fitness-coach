package app.fitnesscoach.life;

import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.Muscle;
import app.fitnesscoach.training.exercise.MovementPattern;
import java.util.Set;

/** Where it hurts, and which movement patterns and muscles load that area. */
public enum BodyArea {
    NECK("Neck", Set.of(MovementPattern.VERTICAL_PUSH, MovementPattern.CARRY, MovementPattern.SHRUG),
            Set.of()),
    SHOULDER("Shoulder", Set.of(MovementPattern.VERTICAL_PUSH, MovementPattern.HORIZONTAL_PUSH,
            MovementPattern.CHEST_FLY, MovementPattern.LATERAL_RAISE, MovementPattern.VERTICAL_PULL),
            Set.of(Muscle.FRONT_DELTS, Muscle.SIDE_DELTS, Muscle.REAR_DELTS)),
    ELBOW("Elbow", Set.of(MovementPattern.ELBOW_EXTENSION, MovementPattern.ELBOW_FLEXION),
            Set.of(Muscle.BICEPS, Muscle.TRICEPS, Muscle.FOREARMS)),
    WRIST("Wrist or hand", Set.of(MovementPattern.ELBOW_FLEXION, MovementPattern.HORIZONTAL_PUSH,
            MovementPattern.CARRY, MovementPattern.WRIST), Set.of(Muscle.FOREARMS)),
    UPPER_BACK("Upper back", Set.of(MovementPattern.HORIZONTAL_PULL, MovementPattern.VERTICAL_PULL),
            Set.of(Muscle.UPPER_BACK, Muscle.LATS)),
    LOWER_BACK("Lower back", Set.of(MovementPattern.HINGE, MovementPattern.SQUAT, MovementPattern.CARRY),
            Set.of(Muscle.LOWER_BACK)),
    HIP("Hip or groin", Set.of(MovementPattern.SQUAT, MovementPattern.LUNGE, MovementPattern.HIP_THRUST,
            MovementPattern.HIP_ADDUCTION, MovementPattern.HINGE), Set.of(Muscle.GLUTES, Muscle.ADDUCTORS)),
    KNEE("Knee", Set.of(MovementPattern.SQUAT, MovementPattern.LUNGE, MovementPattern.KNEE_EXTENSION,
            MovementPattern.KNEE_FLEXION), Set.of(Muscle.QUADS)),
    ANKLE("Ankle or foot", Set.of(MovementPattern.CALF_RAISE, MovementPattern.LUNGE, MovementPattern.SQUAT),
            Set.of(Muscle.CALVES)),
    OTHER("Somewhere else", Set.of(), Set.of());

    private final String label;
    private final Set<MovementPattern> patterns;
    private final Set<Muscle> muscles;

    BodyArea(String label, Set<MovementPattern> patterns, Set<Muscle> muscles) {
        this.label = label;
        this.patterns = patterns;
        this.muscles = muscles;
    }

    public String label() {
        return label;
    }

    public boolean loads(Exercise e) {
        return patterns.contains(e.pattern()) || muscles.contains(e.primaryMuscle());
    }
}
