package app.fitnesscoach.food.catalog;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Kitchen units. Spoons and cups are converted through millilitres and the food's density. */
public enum Unit {
    G, KG, ML, L, TSP, TBSP, CUP, PIECE;

    private static final BigDecimal TSP_ML = new BigDecimal("5");
    private static final BigDecimal TBSP_ML = new BigDecimal("15");
    private static final BigDecimal CUP_ML = new BigDecimal("240");

    /** Grams of the food in this quantity, or throws if the food is not counted in pieces and the unit is PIECE. */
    public BigDecimal toGrams(Food food, BigDecimal quantity) {
        BigDecimal density = food.gramsPerMl() == null ? BigDecimal.ONE : food.gramsPerMl();
        BigDecimal grams = switch (this) {
            case G -> quantity;
            case KG -> quantity.multiply(BigDecimal.valueOf(1000));
            case ML -> quantity.multiply(density);
            case L -> quantity.multiply(BigDecimal.valueOf(1000)).multiply(density);
            case TSP -> quantity.multiply(TSP_ML).multiply(density);
            case TBSP -> quantity.multiply(TBSP_ML).multiply(density);
            case CUP -> quantity.multiply(CUP_ML).multiply(density);
            case PIECE -> {
                if (!food.countable()) {
                    throw new IllegalArgumentException(food.name() + " is not counted in pieces");
                }
                yield quantity.multiply(food.gramsPerPiece());
            }
        };
        return grams.setScale(1, RoundingMode.HALF_UP);
    }
}
