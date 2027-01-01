package app.fitnesscoach.training.exercise;

import static app.fitnesscoach.training.exercise.Equipment.*;
import static app.fitnesscoach.training.exercise.ExerciseCatalog.add;
import static app.fitnesscoach.training.exercise.ExerciseCatalog.addWithoutPhoto;
import static app.fitnesscoach.training.exercise.MovementPattern.*;
import static app.fitnesscoach.training.exercise.Muscle.*;
import static app.fitnesscoach.training.exercise.MusclePart.*;

import java.util.List;

/** The less common exercises. They come after the everyday ones, so suggestions prefer those. */
final class MoreExercises {

    private MoreExercises() {
    }

    static void addAll() {
        // Chest
        add("decline-barbell-press", "Decline barbell press", CHEST, HORIZONTAL_PUSH, BARBELL, List.of(TRICEPS, FRONT_DELTS), "decline bench press", "decline bench");
        add("decline-dumbbell-press", "Decline dumbbell press", CHEST, HORIZONTAL_PUSH, DUMBBELL, List.of(TRICEPS, FRONT_DELTS), "decline dumbbell bench press");
        add("neutral-grip-dumbbell-press", "Neutral-grip dumbbell press", CHEST, HORIZONTAL_PUSH, DUMBBELL, List.of(TRICEPS, FRONT_DELTS), "hammer grip dumbbell press");
        add("one-arm-dumbbell-press", "One-arm dumbbell bench press", CHEST, HORIZONTAL_PUSH, DUMBBELL, List.of(TRICEPS, FRONT_DELTS, ABS));
        add("wide-grip-bench-press", "Wide-grip bench press", CHEST, HORIZONTAL_PUSH, BARBELL, List.of(FRONT_DELTS, TRICEPS), "wide grip bench");
        add("smith-bench-press", "Smith machine bench press", CHEST, HORIZONTAL_PUSH, SMITH, List.of(TRICEPS, FRONT_DELTS), "smith bench press", "smith bench");
        add("smith-decline-press", "Smith machine decline press", CHEST, HORIZONTAL_PUSH, SMITH, List.of(TRICEPS, FRONT_DELTS), "smith decline press");
        add("machine-incline-press", "Machine incline press", CHEST, UPPER_CHEST, HORIZONTAL_PUSH, MACHINE, List.of(FRONT_DELTS, TRICEPS), "incline chest press machine", "plate loaded incline press");
        add("machine-decline-press", "Machine decline press", CHEST, HORIZONTAL_PUSH, MACHINE, List.of(TRICEPS, FRONT_DELTS), "decline chest press machine");
        add("plate-loaded-chest-press", "Plate-loaded chest press", CHEST, HORIZONTAL_PUSH, MACHINE, List.of(TRICEPS, FRONT_DELTS), "hammer strength chest press", "iso lateral chest press", "leverage chest press");
        add("incline-neutral-grip-dumbbell-press", "Incline neutral-grip dumbbell press", CHEST, UPPER_CHEST, HORIZONTAL_PUSH, DUMBBELL, List.of(FRONT_DELTS, TRICEPS), "incline hammer press");
        add("cable-chest-press", "Cable chest press", CHEST, HORIZONTAL_PUSH, CABLE, List.of(TRICEPS, FRONT_DELTS), "standing cable press");
        add("incline-cable-press", "Incline cable press", CHEST, UPPER_CHEST, HORIZONTAL_PUSH, CABLE, List.of(FRONT_DELTS, TRICEPS));
        add("barbell-floor-press", "Barbell floor press", CHEST, HORIZONTAL_PUSH, BARBELL, List.of(TRICEPS, FRONT_DELTS), "floor press");
        add("dumbbell-floor-press", "Dumbbell floor press", CHEST, HORIZONTAL_PUSH, DUMBBELL, List.of(TRICEPS, FRONT_DELTS));
        add("incline-push-up", "Incline push-up", CHEST, HORIZONTAL_PUSH, BODYWEIGHT, List.of(TRICEPS, FRONT_DELTS), "hands elevated push up");
        add("feet-elevated-push-up", "Feet-elevated push-up", CHEST, UPPER_CHEST, HORIZONTAL_PUSH, BODYWEIGHT, List.of(TRICEPS, FRONT_DELTS), "decline push up");
        add("wide-push-up", "Wide push-up", CHEST, HORIZONTAL_PUSH, BODYWEIGHT, List.of(TRICEPS, FRONT_DELTS));
        add("ring-push-up", "Ring push-up", CHEST, HORIZONTAL_PUSH, BODYWEIGHT, List.of(TRICEPS, FRONT_DELTS, ABS), "trx push up", "suspended push up");
        addWithoutPhoto("band-chest-press", "Band chest press", CHEST, HORIZONTAL_PUSH, BAND, List.of(TRICEPS, FRONT_DELTS));
        add("incline-dumbbell-fly", "Incline dumbbell fly", CHEST, UPPER_CHEST, CHEST_FLY, DUMBBELL, List.of(FRONT_DELTS), "incline fly");
        add("decline-dumbbell-fly", "Decline dumbbell fly", CHEST, CHEST_FLY, DUMBBELL, List.of(FRONT_DELTS));
        add("low-cable-fly", "Low-to-high cable fly", CHEST, UPPER_CHEST, CHEST_FLY, CABLE, List.of(FRONT_DELTS), "low cable fly", "low to high crossover");
        addWithoutPhoto("high-cable-fly", "High-to-low cable fly", CHEST, CHEST_FLY, CABLE, List.of(FRONT_DELTS), "high cable fly", "high to low crossover");
        add("lying-cable-fly", "Flat bench cable fly", CHEST, CHEST_FLY, CABLE, List.of(FRONT_DELTS), "lying cable fly");
        add("incline-cable-fly", "Incline cable fly", CHEST, UPPER_CHEST, CHEST_FLY, CABLE, List.of(FRONT_DELTS));
        add("one-arm-cable-fly", "One-arm cable fly", CHEST, CHEST_FLY, CABLE, List.of(FRONT_DELTS), "single arm cable fly");
        add("band-fly", "Band fly", CHEST, CHEST_FLY, BAND, List.of(FRONT_DELTS), "band crossover");
        add("svend-press", "Svend press", CHEST, CHEST_FLY, DUMBBELL, List.of(FRONT_DELTS), "plate squeeze press");
        add("dumbbell-pullover", "Dumbbell pullover", CHEST, CHEST_FLY, DUMBBELL, List.of(LATS, TRICEPS), "pullover");

        // Shoulders
        add("seated-barbell-press", "Seated barbell press", FRONT_DELTS, VERTICAL_PUSH, BARBELL, List.of(TRICEPS, SIDE_DELTS), "seated military press", "seated overhead press");
        add("standing-dumbbell-press", "Standing dumbbell press", FRONT_DELTS, VERTICAL_PUSH, DUMBBELL, List.of(TRICEPS, SIDE_DELTS, ABS), "standing dumbbell shoulder press");
        add("arnold-press", "Arnold press", FRONT_DELTS, VERTICAL_PUSH, DUMBBELL, List.of(TRICEPS, SIDE_DELTS), "arnold dumbbell press");
        add("one-arm-shoulder-press", "One-arm dumbbell shoulder press", FRONT_DELTS, VERTICAL_PUSH, DUMBBELL, List.of(TRICEPS, SIDE_DELTS, ABS), "single arm shoulder press");
        add("smith-shoulder-press", "Smith machine shoulder press", FRONT_DELTS, VERTICAL_PUSH, SMITH, List.of(TRICEPS, SIDE_DELTS), "smith overhead press");
        add("plate-loaded-shoulder-press", "Plate-loaded shoulder press", FRONT_DELTS, VERTICAL_PUSH, MACHINE, List.of(TRICEPS, SIDE_DELTS), "hammer strength shoulder press", "iso lateral shoulder press");
        add("cable-shoulder-press", "Cable shoulder press", FRONT_DELTS, VERTICAL_PUSH, CABLE, List.of(TRICEPS, SIDE_DELTS));
        add("push-press", "Push press", FRONT_DELTS, VERTICAL_PUSH, BARBELL, List.of(TRICEPS, SIDE_DELTS, QUADS));
        add("landmine-press", "Landmine press", FRONT_DELTS, VERTICAL_PUSH, BARBELL, List.of(TRICEPS, CHEST));
        add("kettlebell-press", "Kettlebell press", FRONT_DELTS, VERTICAL_PUSH, KETTLEBELL, List.of(TRICEPS, SIDE_DELTS), "kettlebell shoulder press");
        add("band-shoulder-press", "Band shoulder press", FRONT_DELTS, VERTICAL_PUSH, BAND, List.of(TRICEPS, SIDE_DELTS));
        addWithoutPhoto("pike-push-up", "Pike push-up", FRONT_DELTS, VERTICAL_PUSH, BODYWEIGHT, List.of(TRICEPS, SIDE_DELTS));
        add("handstand-push-up", "Handstand push-up", FRONT_DELTS, VERTICAL_PUSH, BODYWEIGHT, List.of(TRICEPS, SIDE_DELTS), "hspu");
        add("dumbbell-front-raise", "Dumbbell front raise", FRONT_DELTS, LATERAL_RAISE, DUMBBELL, List.of(SIDE_DELTS), "front raise");
        add("cable-front-raise", "Cable front raise", FRONT_DELTS, LATERAL_RAISE, CABLE, List.of(SIDE_DELTS));
        add("plate-front-raise", "Plate front raise", FRONT_DELTS, LATERAL_RAISE, BARBELL, List.of(SIDE_DELTS));
        addWithoutPhoto("barbell-front-raise", "Barbell front raise", FRONT_DELTS, LATERAL_RAISE, BARBELL, List.of(SIDE_DELTS));
        add("seated-lateral-raise", "Seated lateral raise", SIDE_DELTS, LATERAL_RAISE, DUMBBELL, List.of(), "seated dumbbell lateral raise");
        add("one-arm-lateral-raise", "One-arm dumbbell lateral raise", SIDE_DELTS, LATERAL_RAISE, DUMBBELL, List.of(), "leaning lateral raise");
        add("incline-lateral-raise", "Incline lateral raise", SIDE_DELTS, LATERAL_RAISE, DUMBBELL, List.of(), "lying lateral raise");
        add("seated-cable-lateral-raise", "Seated cable lateral raise", SIDE_DELTS, LATERAL_RAISE, CABLE, List.of());
        add("band-lateral-raise", "Band lateral raise", SIDE_DELTS, LATERAL_RAISE, BAND, List.of());
        addWithoutPhoto("cable-y-raise", "Cable Y raise", SIDE_DELTS, LATERAL_RAISE, CABLE, List.of(UPPER_BACK), "y raise");
        add("barbell-upright-row", "Barbell upright row", SIDE_DELTS, LATERAL_RAISE, BARBELL, List.of(UPPER_BACK, FRONT_DELTS), "upright row");
        add("dumbbell-upright-row", "Dumbbell upright row", SIDE_DELTS, LATERAL_RAISE, DUMBBELL, List.of(UPPER_BACK, FRONT_DELTS));
        add("cable-upright-row", "Cable upright row", SIDE_DELTS, LATERAL_RAISE, CABLE, List.of(UPPER_BACK, FRONT_DELTS));
        add("smith-upright-row", "Smith machine upright row", SIDE_DELTS, LATERAL_RAISE, SMITH, List.of(UPPER_BACK, FRONT_DELTS));
        add("seated-rear-delt-raise", "Seated rear delt raise", REAR_DELTS, REAR_DELT_FLY, DUMBBELL, List.of(UPPER_BACK), "seated reverse fly");
        add("incline-rear-delt-raise", "Chest-supported rear delt raise", REAR_DELTS, REAR_DELT_FLY, DUMBBELL, List.of(UPPER_BACK), "incline rear delt fly");
        add("cable-rear-delt-fly", "Cable rear delt fly", REAR_DELTS, REAR_DELT_FLY, CABLE, List.of(UPPER_BACK), "cable reverse fly");
        add("low-cable-rear-delt-raise", "Bent-over cable rear delt raise", REAR_DELTS, REAR_DELT_FLY, CABLE, List.of(UPPER_BACK));
        add("rope-rear-delt-row", "Rope rear delt row", REAR_DELTS, REAR_DELT_FLY, CABLE, List.of(UPPER_BACK, BICEPS));
        add("barbell-rear-delt-row", "Barbell rear delt row", REAR_DELTS, REAR_DELT_FLY, BARBELL, List.of(UPPER_BACK, BICEPS));
        add("band-pull-apart", "Band pull-apart", REAR_DELTS, REAR_DELT_FLY, BAND, List.of(UPPER_BACK), "pull apart");
        addWithoutPhoto("band-face-pull", "Band face pull", REAR_DELTS, REAR_DELT_FLY, BAND, List.of(UPPER_BACK));
        add("cable-external-rotation", "Cable external rotation", REAR_DELTS, REAR_DELT_FLY, CABLE, List.of(), "rotator cuff external rotation");
        add("band-external-rotation", "Band external rotation", REAR_DELTS, REAR_DELT_FLY, BAND, List.of());

        // Back
        add("chin-up", "Chin-up", LATS, VERTICAL_PULL, BODYWEIGHT, List.of(BICEPS, UPPER_BACK), "chinup", "chin ups", "supinated pull up");
        add("neutral-grip-pull-up", "Neutral-grip pull-up", LATS, VERTICAL_PULL, BODYWEIGHT, List.of(BICEPS, UPPER_BACK), "hammer grip pull up");
        addWithoutPhoto("wide-grip-pull-up", "Wide-grip pull-up", LATS, VERTICAL_PULL, BODYWEIGHT, List.of(UPPER_BACK, BICEPS));
        add("band-assisted-pull-up", "Band-assisted pull-up", LATS, VERTICAL_PULL, BAND, List.of(BICEPS, UPPER_BACK), "banded pull up");
        add("wide-grip-pulldown", "Wide-grip pulldown", LATS, VERTICAL_PULL, CABLE, List.of(UPPER_BACK, BICEPS), "wide grip lat pulldown");
        add("underhand-pulldown", "Underhand pulldown", LATS, VERTICAL_PULL, CABLE, List.of(BICEPS, UPPER_BACK), "reverse grip pulldown", "supinated pulldown");
        add("v-bar-pulldown", "V-bar pulldown", LATS, VERTICAL_PULL, CABLE, List.of(BICEPS, UPPER_BACK), "triangle pulldown");
        add("one-arm-pulldown", "One-arm pulldown", LATS, VERTICAL_PULL, CABLE, List.of(BICEPS, UPPER_BACK), "single arm lat pulldown", "one arm lat pulldown");
        add("kneeling-one-arm-pulldown", "Kneeling one-arm pulldown", LATS, VERTICAL_PULL, CABLE, List.of(BICEPS, UPPER_BACK), "half kneeling lat pulldown");
        add("rope-straight-arm-pulldown", "Rope straight-arm pulldown", LATS, VERTICAL_PULL, CABLE, List.of(), "rope pullover");
        addWithoutPhoto("machine-pullover", "Machine pullover", LATS, VERTICAL_PULL, MACHINE, List.of(), "pullover machine");
        add("barbell-pullover", "Barbell pullover", LATS, VERTICAL_PULL, BARBELL, List.of(CHEST, TRICEPS));
        addWithoutPhoto("band-pulldown", "Band pulldown", LATS, VERTICAL_PULL, BAND, List.of(BICEPS, UPPER_BACK), "banded lat pulldown");
        addWithoutPhoto("pendlay-row", "Pendlay row", UPPER_BACK, HORIZONTAL_PULL, BARBELL, List.of(LATS, REAR_DELTS, BICEPS));
        add("underhand-barbell-row", "Underhand barbell row", UPPER_BACK, HORIZONTAL_PULL, BARBELL, List.of(LATS, BICEPS), "yates row", "reverse grip row");
        add("smith-row", "Smith machine row", UPPER_BACK, HORIZONTAL_PULL, SMITH, List.of(LATS, REAR_DELTS, BICEPS), "smith bent over row");
        add("seal-row", "Seal row", UPPER_BACK, HORIZONTAL_PULL, BARBELL, List.of(LATS, REAR_DELTS, BICEPS), "bench pull", "prone barbell row");
        add("t-bar-row", "T-bar row", UPPER_BACK, HORIZONTAL_PULL, BARBELL, List.of(LATS, REAR_DELTS, BICEPS), "t bar row", "tbar row");
        add("landmine-row", "Landmine row", UPPER_BACK, HORIZONTAL_PULL, BARBELL, List.of(LATS, REAR_DELTS, BICEPS));
        add("meadows-row", "One-arm landmine row", LATS, HORIZONTAL_PULL, BARBELL, List.of(UPPER_BACK, REAR_DELTS, BICEPS), "meadows row");
        add("two-dumbbell-row", "Bent-over dumbbell row", UPPER_BACK, HORIZONTAL_PULL, DUMBBELL, List.of(LATS, REAR_DELTS, BICEPS), "two dumbbell row");
        add("kettlebell-row", "Kettlebell row", LATS, HORIZONTAL_PULL, KETTLEBELL, List.of(UPPER_BACK, REAR_DELTS, BICEPS));
        add("renegade-row", "Renegade row", UPPER_BACK, HORIZONTAL_PULL, DUMBBELL, List.of(LATS, ABS, BICEPS));
        add("one-arm-cable-row", "One-arm cable row", LATS, HORIZONTAL_PULL, CABLE, List.of(UPPER_BACK, REAR_DELTS, BICEPS), "single arm cable row");
        addWithoutPhoto("wide-grip-cable-row", "Wide-grip cable row", UPPER_BACK, HORIZONTAL_PULL, CABLE, List.of(LATS, REAR_DELTS, BICEPS), "wide grip seated row");
        add("high-cable-row", "Kneeling high cable row", LATS, HORIZONTAL_PULL, CABLE, List.of(UPPER_BACK, BICEPS));
        add("plate-loaded-row", "Plate-loaded row", UPPER_BACK, HORIZONTAL_PULL, MACHINE, List.of(LATS, REAR_DELTS, BICEPS), "hammer strength row", "iso lateral row");
        add("machine-high-row", "Machine high row", LATS, HORIZONTAL_PULL, MACHINE, List.of(UPPER_BACK, REAR_DELTS, BICEPS), "high row");
        addWithoutPhoto("machine-low-row", "Machine low row", LATS, HORIZONTAL_PULL, MACHINE, List.of(UPPER_BACK, REAR_DELTS, BICEPS), "iso lateral low row");
        add("inverted-row", "Inverted row", UPPER_BACK, HORIZONTAL_PULL, BODYWEIGHT, List.of(LATS, REAR_DELTS, BICEPS), "australian pull up", "bodyweight row");
        add("ring-row", "Ring row", UPPER_BACK, HORIZONTAL_PULL, BODYWEIGHT, List.of(LATS, REAR_DELTS, BICEPS), "trx row", "suspended row");
        addWithoutPhoto("band-row", "Band row", UPPER_BACK, HORIZONTAL_PULL, BAND, List.of(LATS, REAR_DELTS, BICEPS));
        add("barbell-shrug", "Barbell shrug", UPPER_BACK, TRAPS, SHRUG, BARBELL, List.of(FOREARMS), "shrug", "shrugs");
        add("dumbbell-shrug", "Dumbbell shrug", UPPER_BACK, TRAPS, SHRUG, DUMBBELL, List.of(FOREARMS));
        add("cable-shrug", "Cable shrug", UPPER_BACK, TRAPS, SHRUG, CABLE, List.of(FOREARMS));
        add("machine-shrug", "Machine shrug", UPPER_BACK, TRAPS, SHRUG, MACHINE, List.of(FOREARMS));
        addWithoutPhoto("smith-shrug", "Smith machine shrug", UPPER_BACK, TRAPS, SHRUG, SMITH, List.of(FOREARMS));
        add("scapular-pull-up", "Scapular pull-up", UPPER_BACK, TRAPS, SHRUG, BODYWEIGHT, List.of(LATS), "scap pull up");
        add("roman-chair-back-extension", "Flat back extension", LOWER_BACK, HINGE, BODYWEIGHT, List.of(GLUTES, HAMSTRINGS), "flat bench back extension");
        addWithoutPhoto("machine-back-extension", "Machine back extension", LOWER_BACK, HINGE, MACHINE, List.of(GLUTES), "lower back machine");
        add("seated-good-morning", "Seated good morning", LOWER_BACK, HINGE, BARBELL, List.of(GLUTES));
        add("rack-pull", "Rack pull", LOWER_BACK, HINGE, BARBELL, List.of(UPPER_BACK, GLUTES, HAMSTRINGS));
        add("deficit-deadlift", "Deficit deadlift", LOWER_BACK, HINGE, BARBELL, List.of(GLUTES, HAMSTRINGS, QUADS));
        addWithoutPhoto("superman", "Superman", LOWER_BACK, HINGE, BODYWEIGHT, List.of(GLUTES), "supermans");
        addWithoutPhoto("bird-dog", "Bird dog", LOWER_BACK, CORE, BODYWEIGHT, List.of(ABS, GLUTES));

        // Biceps
        add("one-arm-cable-curl", "One-arm cable curl", BICEPS, ELBOW_FLEXION, CABLE, List.of(FOREARMS), "single arm cable curl");
        addWithoutPhoto("high-cable-curl", "High cable curl", BICEPS, ELBOW_FLEXION, CABLE, List.of(), "overhead cable curl");
        addWithoutPhoto("behind-body-cable-curl", "Behind-the-body cable curl", BICEPS, ELBOW_FLEXION, CABLE, List.of(), "bayesian curl");
        add("rope-hammer-curl", "Rope hammer curl", BICEPS, ELBOW_FLEXION, CABLE, List.of(FOREARMS), "cable hammer curl");
        add("cable-preacher-curl", "Cable preacher curl", BICEPS, ELBOW_FLEXION, CABLE, List.of());
        add("lying-cable-curl", "Lying cable curl", BICEPS, ELBOW_FLEXION, CABLE, List.of());
        add("ez-bar-preacher-curl", "EZ-bar preacher curl", BICEPS, ELBOW_FLEXION, EZ_BAR, List.of(), "barbell preacher curl", "scott curl");
        add("dumbbell-preacher-curl", "One-arm dumbbell preacher curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of());
        add("machine-curl", "Machine curl", BICEPS, ELBOW_FLEXION, MACHINE, List.of(FOREARMS), "biceps curl machine");
        add("close-grip-curl", "Close-grip EZ-bar curl", BICEPS, ELBOW_FLEXION, EZ_BAR, List.of(FOREARMS), "close grip curl");
        add("wide-grip-curl", "Wide-grip barbell curl", BICEPS, ELBOW_FLEXION, BARBELL, List.of(FOREARMS));
        add("drag-curl", "Drag curl", BICEPS, ELBOW_FLEXION, BARBELL, List.of(FOREARMS));
        add("spider-curl", "Spider curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of());
        add("prone-incline-curl", "Prone incline dumbbell curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of(), "chest supported curl");
        add("concentration-curl", "Concentration curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of());
        add("seated-dumbbell-curl", "Seated dumbbell curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of(FOREARMS));
        add("alternating-dumbbell-curl", "Alternating dumbbell curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of(FOREARMS), "alternate curl");
        add("cross-body-hammer-curl", "Cross-body hammer curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of(FOREARMS));
        add("incline-hammer-curl", "Incline hammer curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of(FOREARMS));
        add("preacher-hammer-curl", "Preacher hammer curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of(FOREARMS));
        add("zottman-curl", "Zottman curl", BICEPS, ELBOW_FLEXION, DUMBBELL, List.of(FOREARMS));
        addWithoutPhoto("band-curl", "Band curl", BICEPS, ELBOW_FLEXION, BAND, List.of(FOREARMS));

        // Forearms
        add("reverse-barbell-curl", "Reverse barbell curl", FOREARMS, ELBOW_FLEXION, BARBELL, List.of(BICEPS), "reverse curl");
        add("reverse-dumbbell-curl", "Reverse dumbbell curl", FOREARMS, ELBOW_FLEXION, DUMBBELL, List.of(BICEPS));
        add("reverse-cable-curl", "Reverse cable curl", FOREARMS, ELBOW_FLEXION, CABLE, List.of(BICEPS));
        add("barbell-wrist-curl", "Barbell wrist curl", FOREARMS, WRIST, BARBELL, List.of(), "wrist curl", "wrist curls");
        add("dumbbell-wrist-curl", "Dumbbell wrist curl", FOREARMS, WRIST, DUMBBELL, List.of());
        add("cable-wrist-curl", "Cable wrist curl", FOREARMS, WRIST, CABLE, List.of());
        add("reverse-wrist-curl", "Reverse wrist curl", FOREARMS, WRIST, BARBELL, List.of(), "wrist extension");
        add("dumbbell-reverse-wrist-curl", "Dumbbell reverse wrist curl", FOREARMS, WRIST, DUMBBELL, List.of());
        add("wrist-roller", "Wrist roller", FOREARMS, WRIST, BARBELL, List.of());
        add("plate-pinch", "Plate pinch", FOREARMS, WRIST, BARBELL, List.of());
        addWithoutPhoto("dead-hang", "Dead hang", FOREARMS, WRIST, BODYWEIGHT, List.of(LATS), "bar hang");

        // Triceps
        add("straight-bar-pushdown", "Straight-bar pushdown", TRICEPS, TRICEPS_OUTER_HEAD, ELBOW_EXTENSION, CABLE, List.of());
        add("v-bar-pushdown", "V-bar pushdown", TRICEPS, TRICEPS_OUTER_HEAD, ELBOW_EXTENSION, CABLE, List.of());
        add("reverse-grip-pushdown", "Reverse-grip pushdown", TRICEPS, TRICEPS_OUTER_HEAD, ELBOW_EXTENSION, CABLE, List.of(), "underhand pushdown");
        add("one-arm-pushdown", "One-arm pushdown", TRICEPS, TRICEPS_OUTER_HEAD, ELBOW_EXTENSION, CABLE, List.of(), "single arm pushdown");
        addWithoutPhoto("band-pushdown", "Band pushdown", TRICEPS, TRICEPS_OUTER_HEAD, ELBOW_EXTENSION, BAND, List.of());
        add("machine-triceps-extension", "Machine triceps extension", TRICEPS, TRICEPS_OUTER_HEAD, ELBOW_EXTENSION, MACHINE, List.of(), "triceps machine");
        add("dumbbell-kickback", "Dumbbell kickback", TRICEPS, TRICEPS_OUTER_HEAD, ELBOW_EXTENSION, DUMBBELL, List.of(), "triceps kickback", "kickback");
        addWithoutPhoto("cable-kickback", "Cable triceps kickback", TRICEPS, TRICEPS_OUTER_HEAD, ELBOW_EXTENSION, CABLE, List.of());
        add("triceps-dip", "Triceps dip", TRICEPS, TRICEPS_OUTER_HEAD, HORIZONTAL_PUSH, BODYWEIGHT, List.of(CHEST, FRONT_DELTS), "upright dip");
        add("bench-dip", "Bench dip", TRICEPS, TRICEPS_OUTER_HEAD, HORIZONTAL_PUSH, BODYWEIGHT, List.of(CHEST, FRONT_DELTS));
        add("machine-dip", "Machine dip", TRICEPS, TRICEPS_OUTER_HEAD, HORIZONTAL_PUSH, MACHINE, List.of(CHEST, FRONT_DELTS), "seated dip machine", "assisted dip");
        add("close-grip-push-up", "Close-grip push-up", TRICEPS, TRICEPS_OUTER_HEAD, HORIZONTAL_PUSH, BODYWEIGHT, List.of(CHEST, FRONT_DELTS), "diamond push up");
        add("close-grip-dumbbell-press", "Close-grip dumbbell press", TRICEPS, TRICEPS_OUTER_HEAD, HORIZONTAL_PUSH, DUMBBELL, List.of(CHEST, FRONT_DELTS));
        add("smith-close-grip-press", "Smith machine close-grip press", TRICEPS, TRICEPS_OUTER_HEAD, HORIZONTAL_PUSH, SMITH, List.of(CHEST, FRONT_DELTS));
        add("jm-press", "JM press", TRICEPS, TRICEPS_OUTER_HEAD, ELBOW_EXTENSION, BARBELL, List.of(CHEST));
        add("tate-press", "Tate press", TRICEPS, ELBOW_EXTENSION, DUMBBELL, List.of());
        add("lying-dumbbell-extension", "Lying dumbbell triceps extension", TRICEPS, ELBOW_EXTENSION, DUMBBELL, List.of(), "dumbbell skull crusher");
        add("lying-cable-extension", "Lying cable triceps extension", TRICEPS, ELBOW_EXTENSION, CABLE, List.of());
        add("decline-skull-crusher", "Decline skull crusher", TRICEPS, ELBOW_EXTENSION, EZ_BAR, List.of());
        add("rope-overhead-extension", "Rope overhead triceps extension", TRICEPS, TRICEPS_LONG_HEAD, ELBOW_EXTENSION, CABLE, List.of(), "rope overhead extension");
        add("one-arm-overhead-cable-extension", "One-arm overhead cable extension", TRICEPS, TRICEPS_LONG_HEAD, ELBOW_EXTENSION, CABLE, List.of());
        add("one-arm-overhead-dumbbell-extension", "One-arm overhead dumbbell extension", TRICEPS, TRICEPS_LONG_HEAD, ELBOW_EXTENSION, DUMBBELL, List.of());
        add("overhead-barbell-extension", "Overhead barbell triceps extension", TRICEPS, TRICEPS_LONG_HEAD, ELBOW_EXTENSION, BARBELL, List.of(), "standing french press");
        add("seated-overhead-extension", "Seated overhead triceps press", TRICEPS, TRICEPS_LONG_HEAD, ELBOW_EXTENSION, DUMBBELL, List.of(), "seated dumbbell overhead extension");
        add("incline-skull-crusher", "Incline skull crusher", TRICEPS, TRICEPS_LONG_HEAD, ELBOW_EXTENSION, EZ_BAR, List.of(), "incline triceps extension");
        addWithoutPhoto("kettlebell-overhead-extension", "Kettlebell overhead extension", TRICEPS, TRICEPS_LONG_HEAD, ELBOW_EXTENSION, KETTLEBELL, List.of());
        add("band-overhead-extension", "Band overhead extension", TRICEPS, TRICEPS_LONG_HEAD, ELBOW_EXTENSION, BAND, List.of());

        // Quads
        add("box-squat", "Box squat", QUADS, SQUAT, BARBELL, List.of(GLUTES, ADDUCTORS));
        addWithoutPhoto("pause-squat", "Pause squat", QUADS, SQUAT, BARBELL, List.of(GLUTES, ADDUCTORS), "paused squat");
        add("zercher-squat", "Zercher squat", QUADS, SQUAT, BARBELL, List.of(GLUTES, UPPER_BACK));
        add("overhead-squat", "Overhead squat", QUADS, SQUAT, BARBELL, List.of(GLUTES, UPPER_BACK, ABS));
        add("narrow-hack-squat", "Narrow-stance hack squat", QUADS, SQUAT, MACHINE, List.of(GLUTES));
        addWithoutPhoto("pendulum-squat", "Pendulum squat", QUADS, SQUAT, MACHINE, List.of(GLUTES));
        addWithoutPhoto("belt-squat", "Belt squat", QUADS, SQUAT, MACHINE, List.of(GLUTES, ADDUCTORS));
        addWithoutPhoto("v-squat", "V-squat machine", QUADS, SQUAT, MACHINE, List.of(GLUTES, ADDUCTORS), "super squat machine");
        add("lying-machine-squat", "Lying machine squat", QUADS, SQUAT, MACHINE, List.of(GLUTES));
        addWithoutPhoto("horizontal-leg-press", "Horizontal leg press", QUADS, SQUAT, MACHINE, List.of(GLUTES, ADDUCTORS), "seated leg press");
        add("narrow-leg-press", "Narrow-stance leg press", QUADS, SQUAT, MACHINE, List.of(GLUTES));
        addWithoutPhoto("one-leg-press", "One-leg press", QUADS, SQUAT, MACHINE, List.of(GLUTES, ADDUCTORS), "single leg press");
        add("smith-leg-press", "Smith machine leg press", QUADS, SQUAT, SMITH, List.of(GLUTES));
        add("dumbbell-squat", "Dumbbell squat", QUADS, SQUAT, DUMBBELL, List.of(GLUTES));
        add("kettlebell-front-squat", "Kettlebell front squat", QUADS, SQUAT, KETTLEBELL, List.of(GLUTES), "double kettlebell squat");
        add("bodyweight-squat", "Bodyweight squat", QUADS, SQUAT, BODYWEIGHT, List.of(GLUTES), "air squat");
        addWithoutPhoto("pistol-squat", "Pistol squat", QUADS, SQUAT, BODYWEIGHT, List.of(GLUTES), "one leg squat");
        add("band-squat", "Band squat", QUADS, SQUAT, BAND, List.of(GLUTES));
        addWithoutPhoto("wall-sit", "Wall sit", QUADS, SQUAT, BODYWEIGHT, List.of(GLUTES));
        addWithoutPhoto("sissy-squat", "Sissy squat", QUADS, RECTUS_FEMORIS, KNEE_EXTENSION, BODYWEIGHT, List.of());
        addWithoutPhoto("reverse-nordic", "Reverse Nordic curl", QUADS, RECTUS_FEMORIS, KNEE_EXTENSION, BODYWEIGHT, List.of(), "reverse nordic");
        add("one-leg-extension", "One-leg extension", QUADS, RECTUS_FEMORIS, KNEE_EXTENSION, MACHINE, List.of(), "single leg extension");
        add("barbell-lunge", "Barbell lunge", QUADS, LUNGE, BARBELL, List.of(GLUTES));
        add("barbell-walking-lunge", "Barbell walking lunge", QUADS, LUNGE, BARBELL, List.of(GLUTES));
        add("bodyweight-walking-lunge", "Bodyweight walking lunge", QUADS, LUNGE, BODYWEIGHT, List.of(GLUTES), "bodyweight lunge");
        add("split-squat", "Split squat", QUADS, LUNGE, DUMBBELL, List.of(GLUTES), "static lunge");
        add("smith-split-squat", "Smith machine split squat", QUADS, LUNGE, SMITH, List.of(GLUTES));
        add("barbell-step-up", "Barbell step-up", QUADS, LUNGE, BARBELL, List.of(GLUTES));
        addWithoutPhoto("step-down", "Step-down", QUADS, LUNGE, BODYWEIGHT, List.of(GLUTES), "heel tap step down");
        addWithoutPhoto("smith-lunge", "Smith machine reverse lunge", GLUTES, LUNGE, SMITH, List.of(QUADS), "smith reverse lunge");
        add("deficit-reverse-lunge", "Deficit reverse lunge", GLUTES, LUNGE, BARBELL, List.of(QUADS));
        addWithoutPhoto("side-lunge", "Side lunge", ADDUCTORS, LUNGE, DUMBBELL, List.of(GLUTES, QUADS), "lateral lunge", "cossack squat");

        // Hamstrings
        addWithoutPhoto("one-leg-curl", "One-leg lying curl", HAMSTRINGS, HAMSTRINGS_CURL, KNEE_FLEXION, MACHINE, List.of(), "single leg curl");
        add("standing-leg-curl", "Standing leg curl", HAMSTRINGS, HAMSTRINGS_CURL, KNEE_FLEXION, MACHINE, List.of());
        add("nordic-curl", "Nordic curl", HAMSTRINGS, HAMSTRINGS_CURL, KNEE_FLEXION, BODYWEIGHT, List.of(), "nordic hamstring curl");
        add("glute-ham-raise", "Glute-ham raise", HAMSTRINGS, HAMSTRINGS_CURL, KNEE_FLEXION, BODYWEIGHT, List.of(GLUTES), "ghr");
        add("ball-leg-curl", "Swiss ball leg curl", HAMSTRINGS, HAMSTRINGS_CURL, KNEE_FLEXION, BODYWEIGHT, List.of(GLUTES), "stability ball leg curl");
        add("hamstring-slide", "Sliding leg curl", HAMSTRINGS, HAMSTRINGS_CURL, KNEE_FLEXION, BODYWEIGHT, List.of(GLUTES), "slider leg curl");
        addWithoutPhoto("cable-leg-curl", "Cable leg curl", HAMSTRINGS, HAMSTRINGS_CURL, KNEE_FLEXION, CABLE, List.of());
        add("band-leg-curl", "Band leg curl", HAMSTRINGS, HAMSTRINGS_CURL, KNEE_FLEXION, BAND, List.of());
        add("stiff-leg-deadlift", "Stiff-leg deadlift", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, BARBELL, List.of(GLUTES, LOWER_BACK), "stiff legged deadlift", "sldl");
        add("dumbbell-stiff-leg-deadlift", "Dumbbell stiff-leg deadlift", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, DUMBBELL, List.of(GLUTES, LOWER_BACK));
        add("smith-romanian-deadlift", "Smith machine Romanian deadlift", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, SMITH, List.of(GLUTES, LOWER_BACK), "smith rdl");
        add("one-leg-romanian-deadlift", "One-leg Romanian deadlift", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, DUMBBELL, List.of(GLUTES, LOWER_BACK), "single leg rdl", "single leg romanian deadlift");
        addWithoutPhoto("b-stance-romanian-deadlift", "B-stance Romanian deadlift", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, DUMBBELL, List.of(GLUTES, LOWER_BACK), "b stance rdl", "kickstand rdl");
        addWithoutPhoto("cable-romanian-deadlift", "Cable Romanian deadlift", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, CABLE, List.of(GLUTES, LOWER_BACK), "cable rdl");
        add("good-morning", "Good morning", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, BARBELL, List.of(GLUTES, LOWER_BACK), "good mornings");
        add("band-good-morning", "Band good morning", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, BAND, List.of(GLUTES, LOWER_BACK));
        add("reverse-hyperextension", "Reverse hyperextension", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, MACHINE, List.of(GLUTES, LOWER_BACK), "reverse hyper");
        add("kettlebell-swing", "Kettlebell swing", HAMSTRINGS, HAMSTRINGS_HINGE, HINGE, KETTLEBELL, List.of(GLUTES, LOWER_BACK), "kb swing", "swings");

        // Glutes and adductors
        add("sumo-deadlift", "Sumo deadlift", GLUTES, HINGE, BARBELL, List.of(ADDUCTORS, QUADS, HAMSTRINGS, LOWER_BACK));
        addWithoutPhoto("smith-hip-thrust", "Smith machine hip thrust", GLUTES, HIP_THRUST, SMITH, List.of(HAMSTRINGS));
        addWithoutPhoto("dumbbell-hip-thrust", "Dumbbell hip thrust", GLUTES, HIP_THRUST, DUMBBELL, List.of(HAMSTRINGS));
        addWithoutPhoto("one-leg-hip-thrust", "One-leg hip thrust", GLUTES, HIP_THRUST, BODYWEIGHT, List.of(HAMSTRINGS), "single leg hip thrust");
        add("barbell-glute-bridge", "Barbell glute bridge", GLUTES, HIP_THRUST, BARBELL, List.of(HAMSTRINGS));
        add("one-leg-glute-bridge", "One-leg glute bridge", GLUTES, HIP_THRUST, BODYWEIGHT, List.of(HAMSTRINGS), "single leg glute bridge");
        add("cable-glute-kickback", "Cable glute kickback", GLUTES, HIP_THRUST, CABLE, List.of(HAMSTRINGS), "glute kickback", "cable hip extension");
        addWithoutPhoto("machine-glute-kickback", "Machine glute kickback", GLUTES, HIP_THRUST, MACHINE, List.of(HAMSTRINGS), "glute kickback machine");
        add("quadruped-kickback", "Bodyweight glute kickback", GLUTES, HIP_THRUST, BODYWEIGHT, List.of(HAMSTRINGS), "donkey kick");
        add("band-hip-extension", "Band hip extension", GLUTES, HIP_THRUST, BAND, List.of(HAMSTRINGS));
        addWithoutPhoto("frog-pump", "Frog pump", GLUTES, HIP_THRUST, BODYWEIGHT, List.of());
        addWithoutPhoto("curtsy-lunge", "Curtsy lunge", GLUTES, SIDE_GLUTES, LUNGE, DUMBBELL, List.of(QUADS));
        addWithoutPhoto("cable-hip-abduction", "Cable hip abduction", GLUTES, SIDE_GLUTES, HIP_ADDUCTION, CABLE, List.of());
        addWithoutPhoto("standing-hip-abduction-machine", "Standing hip abduction machine", GLUTES, SIDE_GLUTES, HIP_ADDUCTION, MACHINE, List.of());
        add("band-walk", "Band side walk", GLUTES, SIDE_GLUTES, HIP_ADDUCTION, BAND, List.of(), "monster walk", "lateral band walk");
        addWithoutPhoto("side-lying-leg-raise", "Side-lying leg raise", GLUTES, SIDE_GLUTES, HIP_ADDUCTION, BODYWEIGHT, List.of(), "side leg raise");
        addWithoutPhoto("clamshell", "Clamshell", GLUTES, SIDE_GLUTES, HIP_ADDUCTION, BAND, List.of(), "clam");
        add("sumo-squat", "Dumbbell sumo squat", ADDUCTORS, SQUAT, DUMBBELL, List.of(GLUTES, QUADS), "plie squat");
        add("cable-hip-adduction", "Cable hip adduction", ADDUCTORS, HIP_ADDUCTION, CABLE, List.of());
        add("band-hip-adduction", "Band hip adduction", ADDUCTORS, HIP_ADDUCTION, BAND, List.of());
        addWithoutPhoto("copenhagen-plank", "Copenhagen plank", ADDUCTORS, HIP_ADDUCTION, BODYWEIGHT, List.of(ABS));

        // Calves
        add("dumbbell-calf-raise", "Standing dumbbell calf raise", CALVES, GASTROCNEMIUS, CALF_RAISE, DUMBBELL, List.of(), "one leg calf raise", "single leg calf raise");
        add("barbell-calf-raise", "Standing barbell calf raise", CALVES, GASTROCNEMIUS, CALF_RAISE, BARBELL, List.of());
        add("smith-calf-raise", "Smith machine calf raise", CALVES, GASTROCNEMIUS, CALF_RAISE, SMITH, List.of());
        add("donkey-calf-raise", "Donkey calf raise", CALVES, GASTROCNEMIUS, CALF_RAISE, MACHINE, List.of());
        addWithoutPhoto("bodyweight-calf-raise", "Bodyweight calf raise", CALVES, GASTROCNEMIUS, CALF_RAISE, BODYWEIGHT, List.of());
        add("band-calf-raise", "Band calf raise", CALVES, GASTROCNEMIUS, CALF_RAISE, BAND, List.of());
        add("barbell-seated-calf-raise", "Seated barbell calf raise", CALVES, SOLEUS, CALF_RAISE, BARBELL, List.of());
        add("dumbbell-seated-calf-raise", "Seated one-leg dumbbell calf raise", CALVES, SOLEUS, CALF_RAISE, DUMBBELL, List.of());

        // Abs
        add("crunch", "Crunch", ABS, CORE, BODYWEIGHT, List.of(), "crunches");
        add("machine-crunch", "Machine crunch", ABS, CORE, MACHINE, List.of(), "ab machine", "ab crunch machine");
        add("decline-crunch", "Decline crunch", ABS, CORE, BODYWEIGHT, List.of());
        add("ball-crunch", "Swiss ball crunch", ABS, CORE, BODYWEIGHT, List.of(), "stability ball crunch");
        add("weighted-crunch", "Weighted crunch", ABS, CORE, DUMBBELL, List.of());
        add("seated-cable-crunch", "Seated cable crunch", ABS, CORE, CABLE, List.of());
        add("standing-cable-crunch", "Standing cable crunch", ABS, CORE, CABLE, List.of());
        add("sit-up", "Sit-up", ABS, CORE, BODYWEIGHT, List.of(), "sit ups", "situp");
        add("reverse-crunch", "Reverse crunch", ABS, CORE, BODYWEIGHT, List.of());
        add("lying-leg-raise", "Lying leg raise", ABS, CORE, BODYWEIGHT, List.of());
        add("captains-chair-raise", "Captain's chair knee raise", ABS, CORE, BODYWEIGHT, List.of(), "vertical knee raise");
        add("hanging-pike", "Hanging straight-leg raise", ABS, CORE, BODYWEIGHT, List.of(), "toes to bar", "hanging pike");
        add("v-up", "V-up", ABS, CORE, BODYWEIGHT, List.of(), "jackknife");
        add("dead-bug", "Dead bug", ABS, CORE, BODYWEIGHT, List.of(), "deadbug");
        addWithoutPhoto("hollow-hold", "Hollow hold", ABS, CORE, BODYWEIGHT, List.of(), "hollow body hold");
        add("barbell-rollout", "Barbell rollout", ABS, CORE, BARBELL, List.of());
        add("ring-fallout", "Ring fallout", ABS, CORE, BODYWEIGHT, List.of(), "trx fallout", "suspended fallout");
        addWithoutPhoto("mountain-climber", "Mountain climber", ABS, CORE, BODYWEIGHT, List.of(), "mountain climbers");
        add("side-plank", "Side plank", ABS, OBLIQUES, CORE, BODYWEIGHT, List.of(), "side bridge");
        add("russian-twist", "Russian twist", ABS, OBLIQUES, CORE, BODYWEIGHT, List.of(), "russian twists");
        add("cable-woodchop", "Cable woodchop", ABS, OBLIQUES, CORE, CABLE, List.of(), "wood chop", "woodchopper");
        add("cable-lift", "Low-to-high cable woodchop", ABS, OBLIQUES, CORE, CABLE, List.of(), "cable lift");
        add("bicycle-crunch", "Bicycle crunch", ABS, OBLIQUES, CORE, BODYWEIGHT, List.of(), "air bike");
        add("oblique-crunch", "Oblique crunch", ABS, OBLIQUES, CORE, BODYWEIGHT, List.of());
        add("decline-oblique-crunch", "Decline oblique crunch", ABS, OBLIQUES, CORE, BODYWEIGHT, List.of());
        add("dumbbell-side-bend", "Dumbbell side bend", ABS, OBLIQUES, CORE, DUMBBELL, List.of(), "side bend");
        add("cable-side-bend", "Cable side bend", ABS, OBLIQUES, CORE, CABLE, List.of());
        add("landmine-rotation", "Landmine rotation", ABS, OBLIQUES, CORE, BARBELL, List.of(), "landmine 180");
        addWithoutPhoto("machine-rotation", "Machine torso rotation", ABS, OBLIQUES, CORE, MACHINE, List.of(), "rotary torso");
        addWithoutPhoto("suitcase-carry", "Suitcase carry", ABS, OBLIQUES, CARRY, DUMBBELL, List.of(FOREARMS), "one arm farmers walk");
    }
}
