package app.fitnesscoach.training.exercise;

import static app.fitnesscoach.training.exercise.Equipment.*;
import static app.fitnesscoach.training.exercise.MovementPattern.*;
import static app.fitnesscoach.training.exercise.Muscle.*;
import static app.fitnesscoach.training.exercise.MusclePart.*;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The built-in exercise library, tagged by primary and secondary muscles, movement pattern and equipment.
 * It lives in code so it is reviewed like code; ids are stable because set logs and programs point at them.
 */
public final class ExerciseCatalog {

    private static final Set<MovementPattern> COMPOUND = EnumSet.of(
            HORIZONTAL_PUSH, VERTICAL_PUSH, HORIZONTAL_PULL, VERTICAL_PULL, SQUAT, HINGE, LUNGE, HIP_THRUST, CARRY);

    private static final Map<String, Exercise> BY_ID = new LinkedHashMap<>();

    private static final Set<String> EVERYDAY;

    static {
        // Chest and horizontal pushing
        add("barbell-bench-press", "Barbell bench press", CHEST, HORIZONTAL_PUSH, BARBELL, List.of(TRICEPS, FRONT_DELTS), "bench press", "bench", "flat bench press");
        add("dumbbell-bench-press", "Dumbbell bench press", CHEST, HORIZONTAL_PUSH, DUMBBELL, List.of(TRICEPS, FRONT_DELTS), "db bench press", "dumbbell press", "db bench");
        add("incline-barbell-press", "Incline barbell press", CHEST, UPPER_CHEST, HORIZONTAL_PUSH, BARBELL, List.of(FRONT_DELTS, TRICEPS), "incline bench press", "incline bench");
        add("incline-dumbbell-press", "Incline dumbbell press", CHEST, UPPER_CHEST, HORIZONTAL_PUSH, DUMBBELL, List.of(FRONT_DELTS, TRICEPS), "incline db press", "incline dumbbell bench press");
        add("machine-chest-press", "Machine chest press", CHEST, HORIZONTAL_PUSH, MACHINE, List.of(TRICEPS, FRONT_DELTS), "chest press");
        add("smith-incline-press", "Smith machine incline press", CHEST, UPPER_CHEST, HORIZONTAL_PUSH, SMITH, List.of(FRONT_DELTS, TRICEPS), "smith incline press", "incline smith press");
        add("push-up", "Push-up", CHEST, HORIZONTAL_PUSH, BODYWEIGHT, List.of(TRICEPS, FRONT_DELTS), "pushup", "push ups");
        add("dip", "Dip", CHEST, HORIZONTAL_PUSH, BODYWEIGHT, List.of(TRICEPS, FRONT_DELTS), "chest dip", "dips", "parallel bar dip");
        add("cable-fly", "Cable fly", CHEST, CHEST_FLY, CABLE, List.of(FRONT_DELTS), "cable crossover", "cable flye", "crossover");
        add("pec-deck", "Pec deck", CHEST, CHEST_FLY, MACHINE, List.of(FRONT_DELTS), "machine fly", "pec fly", "butterfly");
        add("dumbbell-fly", "Dumbbell fly", CHEST, CHEST_FLY, DUMBBELL, List.of(FRONT_DELTS), "db fly", "dumbbell flye");

        // Shoulders
        add("overhead-press", "Barbell overhead press", FRONT_DELTS, VERTICAL_PUSH, BARBELL, List.of(TRICEPS, SIDE_DELTS), "ohp", "military press", "standing press", "shoulder press barbell");
        add("dumbbell-shoulder-press", "Dumbbell shoulder press", FRONT_DELTS, VERTICAL_PUSH, DUMBBELL, List.of(TRICEPS, SIDE_DELTS), "db shoulder press", "seated dumbbell press", "shoulder press");
        add("machine-shoulder-press", "Machine shoulder press", FRONT_DELTS, VERTICAL_PUSH, MACHINE, List.of(TRICEPS, SIDE_DELTS), "shoulder press machine");
        add("dumbbell-lateral-raise", "Dumbbell lateral raise", SIDE_DELTS, LATERAL_RAISE, DUMBBELL, List.of(), "lateral raise", "side raise", "lateral raises", "db lateral raise");
        add("cable-lateral-raise", "Cable lateral raise", SIDE_DELTS, LATERAL_RAISE, CABLE, List.of(), "cable lateral");
        addWithoutPhoto("machine-lateral-raise", "Machine lateral raise", SIDE_DELTS, LATERAL_RAISE, MACHINE, List.of());
        add("reverse-pec-deck", "Reverse pec deck", REAR_DELTS, REAR_DELT_FLY, MACHINE, List.of(UPPER_BACK), "rear delt fly machine", "reverse fly machine", "rear delt machine");
        add("dumbbell-rear-delt-fly", "Dumbbell rear delt fly", REAR_DELTS, REAR_DELT_FLY, DUMBBELL, List.of(UPPER_BACK), "rear delt fly", "reverse fly", "bent over reverse fly");
        add("face-pull", "Face pull", REAR_DELTS, REAR_DELT_FLY, CABLE, List.of(UPPER_BACK), "face pulls", "cable face pull");

        // Back
        add("pull-up", "Pull-up", LATS, VERTICAL_PULL, BODYWEIGHT, List.of(BICEPS, UPPER_BACK), "pullup", "pull ups");
        add("assisted-pull-up", "Assisted pull-up", LATS, VERTICAL_PULL, MACHINE, List.of(BICEPS, UPPER_BACK), "assisted pullup", "assisted chin up");
        add("lat-pulldown", "Lat pulldown", LATS, VERTICAL_PULL, CABLE, List.of(BICEPS, UPPER_BACK), "pulldown", "lat pull down");
        add("close-grip-pulldown", "Close-grip pulldown", LATS, VERTICAL_PULL, CABLE, List.of(BICEPS, UPPER_BACK), "close grip lat pulldown", "neutral grip pulldown");
        add("machine-pulldown", "Machine pulldown", LATS, VERTICAL_PULL, MACHINE, List.of(BICEPS, UPPER_BACK), "plate loaded pulldown");
        add("barbell-row", "Barbell row", UPPER_BACK, HORIZONTAL_PULL, BARBELL, List.of(LATS, REAR_DELTS, BICEPS), "bent over row", "bent-over row", "bb row");
        add("dumbbell-row", "One-arm dumbbell row", LATS, HORIZONTAL_PULL, DUMBBELL, List.of(UPPER_BACK, REAR_DELTS, BICEPS), "db row", "dumbbell row", "single arm row", "one arm row");
        add("seated-cable-row", "Seated cable row", UPPER_BACK, HORIZONTAL_PULL, CABLE, List.of(LATS, REAR_DELTS, BICEPS), "cable row", "seated row", "low row");
        add("chest-supported-row", "Chest-supported row", UPPER_BACK, HORIZONTAL_PULL, MACHINE, List.of(LATS, REAR_DELTS, BICEPS), "machine row", "chest supported row");
        add("incline-dumbbell-row", "Incline dumbbell row", UPPER_BACK, HORIZONTAL_PULL, DUMBBELL, List.of(LATS, REAR_DELTS, BICEPS), "chest supported dumbbell row");
        add("straight-arm-pulldown", "Straight-arm pulldown", LATS, VERTICAL_PULL, CABLE, List.of(), "straight arm pulldown", "lat prayer", "cable pullover");

        // Arms
        add("barbell-curl", "Barbell curl", BICEPS, ELBOW_FLEXION, BARBELL, List.of(FOREARMS), "bb curl", "standing curl");
        add("ez-bar-curl", "EZ-bar curl", BICEPS, ELBOW_FLEXION, EZ_BAR, List.of(FOREARMS), "ez curl", "ez bar curl");
        add("dumbbell-curl", "Dumbbell curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of(FOREARMS), "db curl", "biceps curl", "bicep curl", "curl");
        add("incline-dumbbell-curl", "Incline dumbbell curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of(), "incline curl");
        add("hammer-curl", "Hammer curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of(FOREARMS), "hammer curls");
        add("cable-curl", "Cable curl", BICEPS, ELBOW_FLEXION, CABLE, List.of(FOREARMS), "cable biceps curl");
        add("preacher-curl", "Preacher curl", BICEPS, ELBOW_FLEXION, MACHINE, List.of(), "machine preacher curl", "preacher");
        add("triceps-pushdown", "Triceps pushdown", TRICEPS, TRICEPS_OUTER_HEAD, ELBOW_EXTENSION, CABLE, List.of(), "pushdown", "tricep pushdown", "rope pushdown", "cable pushdown");
        add("overhead-cable-extension", "Overhead cable triceps extension", TRICEPS, TRICEPS_LONG_HEAD, ELBOW_EXTENSION, CABLE, List.of(), "overhead triceps extension", "overhead extension", "cable overhead extension");
        add("skull-crusher", "Skull crusher", TRICEPS, ELBOW_EXTENSION, EZ_BAR, List.of(), "skullcrusher", "lying triceps extension", "skull crushers");
        add("dumbbell-overhead-extension", "Dumbbell overhead extension", TRICEPS, TRICEPS_LONG_HEAD, ELBOW_EXTENSION, DUMBBELL, List.of(), "db overhead extension", "french press");
        add("close-grip-bench-press", "Close-grip bench press", TRICEPS, TRICEPS_OUTER_HEAD, HORIZONTAL_PUSH, BARBELL, List.of(CHEST, FRONT_DELTS), "close grip bench", "cgbp");

        // Quads, squats and lunges
        add("back-squat", "Barbell back squat", QUADS, SQUAT, BARBELL, List.of(GLUTES, ADDUCTORS), "squat", "back squat", "barbell squat", "squats");
        add("front-squat", "Front squat", QUADS, SQUAT, BARBELL, List.of(GLUTES), "front squats");
        add("hack-squat", "Hack squat", QUADS, SQUAT, MACHINE, List.of(GLUTES), "machine hack squat");
        add("leg-press", "Leg press", QUADS, SQUAT, MACHINE, List.of(GLUTES, ADDUCTORS), "45 degree leg press", "leg press machine");
        add("smith-squat", "Smith machine squat", QUADS, SQUAT, SMITH, List.of(GLUTES), "smith squat");
        add("goblet-squat", "Goblet squat", QUADS, SQUAT, DUMBBELL, List.of(GLUTES), "dumbbell goblet squat", "kettlebell goblet squat");
        add("bulgarian-split-squat", "Bulgarian split squat", QUADS, LUNGE, DUMBBELL, List.of(GLUTES), "bss", "rear foot elevated split squat");
        add("walking-lunge", "Walking lunge", QUADS, LUNGE, DUMBBELL, List.of(GLUTES), "lunges", "lunge", "dumbbell lunge");
        add("reverse-lunge", "Reverse lunge", GLUTES, LUNGE, DUMBBELL, List.of(QUADS), "reverse lunges");
        add("step-up", "Step-up", QUADS, LUNGE, DUMBBELL, List.of(GLUTES), "step ups", "box step up");
        add("leg-extension", "Leg extension", QUADS, RECTUS_FEMORIS, KNEE_EXTENSION, MACHINE, List.of(), "leg extensions", "quad extension");

        // Hamstrings, glutes and hinges
        add("deadlift", "Deadlift", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, BARBELL, List.of(GLUTES, LOWER_BACK, UPPER_BACK), "conventional deadlift", "deadlifts", "dl");
        add("romanian-deadlift", "Romanian deadlift", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, BARBELL, List.of(GLUTES, LOWER_BACK), "rdl", "romanian dl");
        add("dumbbell-romanian-deadlift", "Dumbbell Romanian deadlift", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, DUMBBELL, List.of(GLUTES, LOWER_BACK), "db rdl", "dumbbell rdl");
        add("trap-bar-deadlift", "Trap bar deadlift", QUADS, HINGE, BARBELL, List.of(GLUTES, HAMSTRINGS, LOWER_BACK), "hex bar deadlift", "trap bar dl");
        add("back-extension", "45° back extension", GLUTES, HINGE, BODYWEIGHT, List.of(HAMSTRINGS, LOWER_BACK), "hyperextension", "back extension", "45 degree back extension");
        add("cable-pull-through", "Cable pull-through", GLUTES, HINGE, CABLE, List.of(HAMSTRINGS), "pull through");
        add("hip-thrust", "Barbell hip thrust", GLUTES, HIP_THRUST, BARBELL, List.of(HAMSTRINGS), "hip thrust", "hip thrusts", "barbell hip thrust");
        addWithoutPhoto("machine-hip-thrust", "Machine hip thrust", GLUTES, HIP_THRUST, MACHINE, List.of(HAMSTRINGS), "glute drive");
        add("glute-bridge", "Glute bridge", GLUTES, HIP_THRUST, BODYWEIGHT, List.of(HAMSTRINGS), "bridge", "glute bridges");
        add("seated-leg-curl", "Seated leg curl", HAMSTRINGS, HAMSTRINGS_CURL, KNEE_FLEXION, MACHINE, List.of(), "leg curl", "seated hamstring curl", "hamstring curl");
        add("lying-leg-curl", "Lying leg curl", HAMSTRINGS, HAMSTRINGS_CURL, KNEE_FLEXION, MACHINE, List.of(), "prone leg curl", "lying hamstring curl");
        add("hip-adduction-machine", "Hip adduction machine", ADDUCTORS, HIP_ADDUCTION, MACHINE, List.of(), "adductor machine", "adduction");
        add("hip-abduction-machine", "Hip abduction machine", GLUTES, SIDE_GLUTES, HIP_ADDUCTION, MACHINE, List.of(), "abductor machine", "abduction");

        // Calves
        add("standing-calf-raise", "Standing calf raise", CALVES, GASTROCNEMIUS, CALF_RAISE, MACHINE, List.of(), "calf raise", "calf raises", "standing calf raises");
        add("seated-calf-raise", "Seated calf raise", CALVES, SOLEUS, CALF_RAISE, MACHINE, List.of(), "seated calf raises");
        add("leg-press-calf-raise", "Leg press calf raise", CALVES, GASTROCNEMIUS, CALF_RAISE, MACHINE, List.of(), "calf press");

        // Core
        add("plank", "Plank", ABS, CORE, BODYWEIGHT, List.of(), "planks", "front plank");
        add("cable-crunch", "Cable crunch", ABS, CORE, CABLE, List.of(), "kneeling cable crunch", "rope crunch");
        add("hanging-leg-raise", "Hanging leg raise", ABS, CORE, BODYWEIGHT, List.of(), "leg raise", "hanging knee raise", "leg raises");
        add("ab-wheel", "Ab wheel rollout", ABS, CORE, BODYWEIGHT, List.of(), "ab rollout", "rollout", "ab wheel");
        add("pallof-press", "Pallof press", ABS, OBLIQUES, CORE, CABLE, List.of(), "anti rotation press");
        add("farmers-carry", "Farmer's carry", FOREARMS, CARRY, DUMBBELL, List.of(UPPER_BACK, ABS), "farmers walk", "farmer walk", "farmers carry");

        EVERYDAY = Set.copyOf(BY_ID.keySet());
        MoreExercises.addAll();
    }

    private ExerciseCatalog() {
    }

    static void add(String id, String name, Muscle primary, MovementPattern pattern, Equipment equipment,
                    List<Muscle> secondary, String... aliases) {
        put(id, name, primary, null, pattern, equipment, secondary, true, aliases);
    }

    static void add(String id, String name, Muscle primary, MusclePart part, MovementPattern pattern,
                    Equipment equipment, List<Muscle> secondary, String... aliases) {
        put(id, name, primary, part, pattern, equipment, secondary, true, aliases);
    }

    /** For exercises we have no matching photo of. Another exercise's photo would show the wrong movement. */
    static void addWithoutPhoto(String id, String name, Muscle primary, MovementPattern pattern, Equipment equipment,
                                List<Muscle> secondary, String... aliases) {
        put(id, name, primary, null, pattern, equipment, secondary, false, aliases);
    }

    static void addWithoutPhoto(String id, String name, Muscle primary, MusclePart part, MovementPattern pattern,
                                Equipment equipment, List<Muscle> secondary, String... aliases) {
        put(id, name, primary, part, pattern, equipment, secondary, false, aliases);
    }

    private static void put(String id, String name, Muscle primary, MusclePart part, MovementPattern pattern,
                            Equipment equipment, List<Muscle> secondary, boolean photo, String... aliases) {
        Exercise e = new Exercise(id, name, primary, part, secondary, pattern, equipment,
                COMPOUND.contains(pattern), false, photo, List.of(aliases));
        if (BY_ID.put(id, e) != null) {
            throw new IllegalStateException("Duplicate exercise id " + id);
        }
    }

    /** One of the exercises most people do, as opposed to a less common variation. */
    static boolean everyday(String id) {
        return EVERYDAY.contains(id);
    }

    public static List<Exercise> all() {
        return List.copyOf(BY_ID.values());
    }

    public static Optional<Exercise> find(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static Exercise get(String id) {
        return find(id).orElseThrow(() -> new IllegalArgumentException("Unknown exercise " + id));
    }
}
