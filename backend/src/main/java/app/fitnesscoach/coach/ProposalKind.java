package app.fitnesscoach.coach;

/** What accepting a weekly check-in proposal changes. */
public enum ProposalKind {
    /** Daily calorie target up or down; protein stays, carbs (then fat) absorb the change. */
    KCAL_CHANGE,
    /** A new goal and pace, with targets recalculated, e.g. recomp to lean bulk. */
    SWITCH_GOAL
}
