package app.fitnesscoach.training.exercise;

/** How an exercise moves. Swaps stay within the same pattern so the training effect is kept. */
public enum MovementPattern {
    HORIZONTAL_PUSH(Region.PUSH),
    VERTICAL_PUSH(Region.PUSH),
    CHEST_FLY(Region.PUSH),
    LATERAL_RAISE(Region.PUSH),
    ELBOW_EXTENSION(Region.PUSH),
    HORIZONTAL_PULL(Region.PULL),
    VERTICAL_PULL(Region.PULL),
    REAR_DELT_FLY(Region.PULL),
    ELBOW_FLEXION(Region.PULL),
    SHRUG(Region.PULL),
    WRIST(Region.PULL),
    SQUAT(Region.LOWER),
    HINGE(Region.LOWER),
    LUNGE(Region.LOWER),
    HIP_THRUST(Region.LOWER),
    KNEE_EXTENSION(Region.LOWER),
    KNEE_FLEXION(Region.LOWER),
    HIP_ADDUCTION(Region.LOWER),
    CALF_RAISE(Region.LOWER),
    CORE(Region.CORE),
    CARRY(Region.CORE);

    /** The body region a pattern loads, used to compare what a program day already trains. */
    public enum Region { PUSH, PULL, LOWER, CORE }

    private final Region region;

    MovementPattern(Region region) {
        this.region = region;
    }

    public Region region() {
        return region;
    }
}
