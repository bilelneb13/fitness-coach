package app.fitnesscoach.food.nutrition;

import java.math.BigDecimal;

/** The meals of a day, with the share of daily calories each one gets when splitting a pot. */
public enum MealType {
    BREAKFAST("0.25"),
    LUNCH("0.35"),
    DINNER("0.30"),
    SNACK("0.10");

    private final BigDecimal dayShare;

    MealType(String dayShare) {
        this.dayShare = new BigDecimal(dayShare);
    }

    public BigDecimal dayShare() {
        return dayShare;
    }
}
