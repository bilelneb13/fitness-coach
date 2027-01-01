package app.fitnesscoach.training.routine;

/** Moving drills come before the weights, held stretches after. */
public enum Phase {
    BEFORE(3),
    AFTER(2);

    private final int shortCount;

    Phase(int shortCount) {
        this.shortCount = shortCount;
    }

    /** How many drills, from the top of the routine, make the "short on time" version. */
    public int shortCount() {
        return shortCount;
    }
}
