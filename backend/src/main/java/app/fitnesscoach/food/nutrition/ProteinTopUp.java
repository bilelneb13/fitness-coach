package app.fitnesscoach.food.nutrition;

import java.math.BigDecimal;

/**
 * Whey counts as food. When a day's plan falls short of the protein target by 15 g or more, suggest one or two
 * 30 g scoops (about 23 g of protein each). Never more than two: the rest should come from meals.
 */
public final class ProteinTopUp {

    public static final BigDecimal MIN_GAP = new BigDecimal("15");
    public static final BigDecimal SCOOP_GRAMS = new BigDecimal("30");
    private static final BigDecimal TWO_SCOOP_GAP = new BigDecimal("35");

    private ProteinTopUp() {
    }

    /** Scoops to suggest (0, 1 or 2) for a planned protein total against a target. */
    public static int scoops(BigDecimal targetProtein, BigDecimal plannedProtein) {
        if (targetProtein == null) {
            return 0;
        }
        BigDecimal gap = targetProtein.subtract(plannedProtein);
        if (gap.compareTo(MIN_GAP) < 0) {
            return 0;
        }
        return gap.compareTo(TWO_SCOOP_GAP) >= 0 ? 2 : 1;
    }
}
