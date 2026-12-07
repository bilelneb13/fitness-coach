package app.fitnesscoach.food.nutrition;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Splits one pot into portions. Each portion has a calorie budget (the person's daily target times the meal's
 * share of the day); the pot is shared in proportion to those budgets. Deterministic and tested.
 * <ul>
 *   <li>With no scale given, it picks how much of the recipe to cook: enough for all budgets, rounded up to a
 *       quarter of the recipe. What is left over stays in the pot as a spare share.</li>
 *   <li>With a scale given (cook the recipe as written, or doubled), portions get their budget if the pot is
 *       big enough; if not, everyone gets the same fraction of their budget.</li>
 * </ul>
 * Shares are tenths of a percent of the pot, rounded down, so they never add up to more than the pot.
 */
public final class PortionSplitter {

    private static final BigDecimal QUARTER = new BigDecimal("0.25");
    private static final BigDecimal MAX_SCALE = new BigDecimal("20");

    public record Split(BigDecimal scale, List<BigDecimal> shares, BigDecimal spare, boolean potTooSmall) {
    }

    private PortionSplitter() {
    }

    /**
     * @param recipeKcal calories of the whole recipe as written (scale 1)
     * @param budgets    calorie budget of each portion, in order
     * @param fixedScale how much of the recipe will be cooked, or null to let the splitter choose
     */
    public static Split split(BigDecimal recipeKcal, List<BigDecimal> budgets, BigDecimal fixedScale) {
        if (recipeKcal.signum() <= 0) {
            throw new IllegalArgumentException("The recipe has no calories yet; add ingredients first");
        }
        if (budgets.isEmpty()) {
            throw new IllegalArgumentException("Add at least one portion");
        }
        BigDecimal needed = budgets.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal scale = fixedScale;
        if (scale == null) {
            BigDecimal quarters = needed.divide(recipeKcal.multiply(QUARTER), 0, RoundingMode.CEILING);
            scale = quarters.max(BigDecimal.ONE).multiply(QUARTER).min(MAX_SCALE);
        }
        if (scale.signum() <= 0) {
            throw new IllegalArgumentException("Scale must be above zero");
        }
        BigDecimal pot = recipeKcal.multiply(scale);
        boolean tooSmall = pot.compareTo(needed) < 0;
        BigDecimal divisor = tooSmall ? needed : pot;

        List<BigDecimal> shares = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (BigDecimal b : budgets) {
            BigDecimal share = b.divide(divisor, 3, RoundingMode.FLOOR);
            shares.add(share);
            total = total.add(share);
        }
        return new Split(scale.stripTrailingZeros(), shares, BigDecimal.ONE.subtract(total), tooSmall);
    }

    /** A practical count for one share: half units, e.g. 2.5 ladles out of a 10-ladle pot. */
    public static BigDecimal units(BigDecimal share, BigDecimal totalUnits) {
        if (totalUnits == null) {
            return null;
        }
        return share.multiply(totalUnits).multiply(BigDecimal.TWO).setScale(0, RoundingMode.HALF_UP)
                .divide(BigDecimal.TWO, 1, RoundingMode.UNNECESSARY);
    }
}
