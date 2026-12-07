package app.fitnesscoach.food.plan;

import java.math.BigDecimal;

/**
 * The plan is the log: a planned portion counts as eaten unless the person declares a change.
 * MORE and LESS mean "a bit more" and "a bit less": a quarter of the portion either way.
 */
public enum PortionStatus {
    PLANNED("1"),
    MORE("1.25"),
    LESS("0.75"),
    SKIPPED("0"),
    SWAPPED(null),
    ATE_OUT(null);

    private final BigDecimal factor;

    PortionStatus(String factor) {
        this.factor = factor == null ? null : new BigDecimal(factor);
    }

    /** Multiplier on the planned portion, or null when the portion was replaced by something else. */
    public BigDecimal factor() {
        return factor;
    }

    public boolean replaced() {
        return factor == null;
    }

    public boolean onPlan() {
        return this == PLANNED || this == MORE || this == LESS;
    }
}
