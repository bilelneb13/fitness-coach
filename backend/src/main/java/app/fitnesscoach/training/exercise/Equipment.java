package app.fitnesscoach.training.exercise;

import java.math.BigDecimal;

public enum Equipment {
    BARBELL("2.5"),
    EZ_BAR("2.5"),
    DUMBBELL("2"),
    MACHINE("2.5"),
    CABLE("2.5"),
    SMITH("2.5"),
    KETTLEBELL("4"),
    BODYWEIGHT("0"),
    BAND("0");

    private final BigDecimal defaultStepKg;

    Equipment(String defaultStepKg) {
        this.defaultStepKg = new BigDecimal(defaultStepKg);
    }

    /** The usual smallest weight jump for this kind of equipment, used by double progression. */
    public BigDecimal defaultStepKg() {
        return defaultStepKg;
    }
}
