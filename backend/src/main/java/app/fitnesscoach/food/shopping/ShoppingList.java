package app.fitnesscoach.food.shopping;

import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodCategory;
import app.fitnesscoach.food.catalog.FoodTag;
import app.fitnesscoach.food.catalog.Unit;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Adds up the week's pots into shop quantities. Pure logic, no database. */
public final class ShoppingList {

    /** One ingredient line of one pot, already scaled. Food may be null for lines not matched to a food. */
    public record Need(Food food, String label, BigDecimal quantity, Unit unit, String recipeName) {
    }

    public record Item(String key, String name, FoodCategory category, String amount, BigDecimal grams,
                       List<String> recipes, String note) {
    }

    private ShoppingList() {
    }

    public static List<Item> build(List<Need> needs, boolean anyoneHalal) {
        Map<String, Acc> byKey = new LinkedHashMap<>();
        for (Need n : needs) {
            String key = n.food() != null ? n.food().id() : "text:" + n.label().trim().toLowerCase();
            Acc acc = byKey.computeIfAbsent(key, k -> new Acc(n.food(), n.label()));
            acc.recipes.add(n.recipeName());
            if (n.food() == null) {
                acc.unmatched = true;
                continue;
            }
            BigDecimal grams;
            try {
                grams = n.unit().toGrams(n.food(), n.quantity());
            } catch (IllegalArgumentException e) {
                acc.unmatched = true;
                continue;
            }
            acc.grams = acc.grams.add(grams);
            if (n.unit() == Unit.PIECE) {
                acc.pieces = acc.pieces.add(n.quantity());
            } else {
                acc.allPieces = false;
            }
        }
        List<Item> out = new ArrayList<>();
        for (var e : byKey.entrySet()) {
            Acc a = e.getValue();
            if (a.food != null && a.food.kcal().signum() == 0 && a.grams.signum() == 0) {
                // salt and spices: still listed, with no amount
                out.add(new Item(e.getKey(), a.food.name(), a.food.category(), "", BigDecimal.ZERO,
                        List.copyOf(a.recipes), "check the cupboard"));
                continue;
            }
            String name = a.food == null ? a.label : a.food.name();
            FoodCategory category = a.food == null ? FoodCategory.OTHER : a.food.category();
            String amount = a.food == null || a.unmatched && a.grams.signum() == 0 ? "see recipe" : amount(a);
            String note = a.food != null && anyoneHalal && a.food.tags().contains(FoodTag.MEAT) ? "halal" : null;
            out.add(new Item(e.getKey(), name, category, amount, a.grams.setScale(0, RoundingMode.HALF_UP),
                    List.copyOf(a.recipes), note));
        }
        out.sort(Comparator.comparing(Item::category).thenComparing(Item::name));
        return out;
    }

    private static String amount(Acc a) {
        if (a.allPieces && a.food.countable() && a.pieces.signum() > 0) {
            BigDecimal count = a.pieces.setScale(0, RoundingMode.CEILING);
            String piece = a.food.pieceName();
            return count.toPlainString() + " " + (count.compareTo(BigDecimal.ONE) == 0 ? piece : plural(piece));
        }
        if (a.grams.compareTo(BigDecimal.valueOf(1000)) >= 0) {
            return a.grams.divide(BigDecimal.valueOf(1000), 2, RoundingMode.HALF_UP).stripTrailingZeros()
                    .toPlainString() + " kg";
        }
        // Round up to 10 g: nobody buys 337 g of rice.
        BigDecimal tens = a.grams.divide(BigDecimal.TEN, 0, RoundingMode.CEILING).multiply(BigDecimal.TEN);
        return tens.max(BigDecimal.TEN).toPlainString() + " g";
    }

    private static String plural(String w) {
        if (w.endsWith("o")) {
            return w + "es";
        }
        return w.endsWith("s") ? w : w + "s";
    }

    private static final class Acc {
        final Food food;
        final String label;
        final Set<String> recipes = new LinkedHashSet<>();
        BigDecimal grams = BigDecimal.ZERO;
        BigDecimal pieces = BigDecimal.ZERO;
        boolean allPieces = true;
        boolean unmatched;

        Acc(Food food, String label) {
            this.food = food;
            this.label = label;
        }
    }
}
