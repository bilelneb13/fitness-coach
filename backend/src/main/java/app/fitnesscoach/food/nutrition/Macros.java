package app.fitnesscoach.food.nutrition;

import app.fitnesscoach.food.catalog.Food;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Energy and macronutrients. Arithmetic keeps full precision; {@link #rounded()} is for display. */
public record Macros(BigDecimal kcal, BigDecimal protein, BigDecimal carbs, BigDecimal fat) {

    public static final Macros ZERO = new Macros(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public static Macros of(double kcal, double protein, double carbs, double fat) {
        return new Macros(BigDecimal.valueOf(kcal), BigDecimal.valueOf(protein), BigDecimal.valueOf(carbs),
                BigDecimal.valueOf(fat));
    }

    /** What this many grams of the food contain. */
    public static Macros of(Food food, BigDecimal grams) {
        BigDecimal f = grams.divide(HUNDRED, 6, RoundingMode.HALF_UP);
        return new Macros(food.kcal().multiply(f), food.protein().multiply(f), food.carbs().multiply(f),
                food.fat().multiply(f));
    }

    public Macros plus(Macros o) {
        return new Macros(kcal.add(o.kcal), protein.add(o.protein), carbs.add(o.carbs), fat.add(o.fat));
    }

    public Macros times(BigDecimal factor) {
        return new Macros(kcal.multiply(factor), protein.multiply(factor), carbs.multiply(factor),
                fat.multiply(factor));
    }

    /** Whole kcal, protein/carbs/fat to one decimal. */
    public Macros rounded() {
        return new Macros(kcal.setScale(0, RoundingMode.HALF_UP), protein.setScale(1, RoundingMode.HALF_UP),
                carbs.setScale(1, RoundingMode.HALF_UP), fat.setScale(1, RoundingMode.HALF_UP));
    }
}
