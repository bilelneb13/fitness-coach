package app.fitnesscoach.training.session;

/** How a mobility or cardio block went. The minimum version counts as done: it keeps the habit alive. */
public enum BlockStatus {
    DONE,
    MINIMUM,
    SKIPPED;

    public boolean counts() {
        return this == DONE || this == MINIMUM;
    }
}
