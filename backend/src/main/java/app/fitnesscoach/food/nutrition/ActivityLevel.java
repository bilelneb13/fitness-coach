package app.fitnesscoach.food.nutrition;

import java.math.BigDecimal;

/** Multipliers on resting energy (the usual Harris-Benedict/Mifflin activity factors). */
public enum ActivityLevel {
    SEDENTARY("1.2", "Desk job, little walking, no training"),
    LIGHT("1.375", "Training 1-3 days a week or lots of walking"),
    MODERATE("1.55", "Training 3-5 days a week plus about 8,000 steps"),
    VERY_ACTIVE("1.725", "Training 6-7 days a week or a physical job");

    private final BigDecimal factor;
    private final String description;

    ActivityLevel(String factor, String description) {
        this.factor = new BigDecimal(factor);
        this.description = description;
    }

    public BigDecimal factor() {
        return factor;
    }

    public String description() {
        return description;
    }
}
