package app.fitnesscoach.training.session;

/** Raising the weight between normal sets is ordinary training and needs no type of its own. */
public enum SetType {
    NORMAL,
    WARM_UP,
    /** The weight is lowered and the work goes on with no rest. */
    DROP
}
