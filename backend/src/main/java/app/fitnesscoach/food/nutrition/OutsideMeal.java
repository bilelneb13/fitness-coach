package app.fitnesscoach.food.nutrition;

import java.math.BigDecimal;

/**
 * Rough estimates for meals eaten out, so nobody has to guess numbers at the table. Typical restaurant portions,
 * averaged from published nutrition data of common chains and CIQUAL dishes. Deliberately rough: the weekly
 * trend absorbs the error. AI estimates from a text or a photo come in a later phase.
 */
public enum OutsideMeal {
    BURGER_AND_FRIES("Burger and fries", 1100, 40, 110, 55),
    PIZZA("Pizza (whole)", 1000, 42, 120, 38),
    KEBAB_OR_TACOS("Kebab, tacos or wrap with fries", 1200, 50, 120, 55),
    SUSHI("Sushi (12-14 pieces)", 650, 30, 100, 12),
    PASTA_DISH("Pasta dish", 900, 30, 110, 35),
    RESTAURANT_SALAD("Restaurant salad", 600, 30, 30, 40),
    GRILLED_PLATE("Grilled meat or fish with sides", 800, 50, 60, 35),
    ASIAN_TAKEAWAY("Asian takeaway (rice or noodles)", 900, 35, 110, 32),
    SANDWICH("Sandwich or panini", 550, 25, 60, 22),
    BRUNCH("Brunch plate", 900, 35, 80, 48),
    DESSERT("Dessert or pastry", 400, 6, 50, 18),
    SNACK("Snack (bar, crisps, biscuits)", 250, 4, 30, 12);

    public enum Size {
        LIGHT("0.75"), NORMAL("1"), BIG("1.3");

        private final BigDecimal factor;

        Size(String factor) {
            this.factor = new BigDecimal(factor);
        }

        public BigDecimal factor() {
            return factor;
        }
    }

    private final String label;
    private final Macros macros;

    OutsideMeal(String label, double kcal, double protein, double carbs, double fat) {
        this.label = label;
        this.macros = Macros.of(kcal, protein, carbs, fat);
    }

    public String label() {
        return label;
    }

    public Macros estimate(Size size) {
        return macros.times((size == null ? Size.NORMAL : size).factor()).rounded();
    }
}
