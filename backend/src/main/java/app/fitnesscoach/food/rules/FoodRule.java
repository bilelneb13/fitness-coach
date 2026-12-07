package app.fitnesscoach.food.rules;

import static app.fitnesscoach.food.catalog.FoodTag.*;

import app.fitnesscoach.food.catalog.FoodTag;
import java.util.Set;

/**
 * Hard food rules a person picks from a list. A hard rule of anyone who eats a meal applies to it:
 * a recipe that breaks it cannot be planned for them, and AI suggestions never break it.
 * Dislikes are separate and soft (see {@link FoodProfile}).
 */
public enum FoodRule {
    HALAL("Halal", Set.of(PORK, ALCOHOL)),
    NO_PORK("No pork", Set.of(PORK)),
    VEGETARIAN("Vegetarian", Set.of(MEAT, PORK, FISH, SHELLFISH)),
    NUT_ALLERGY("Nut allergy", Set.of(NUTS)),
    GLUTEN_FREE("Gluten-free", Set.of(GLUTEN)),
    LACTOSE_FREE("Lactose-free", Set.of(LACTOSE)),
    SHELLFISH_ALLERGY("Shellfish allergy", Set.of(SHELLFISH)),
    EGG_ALLERGY("Egg allergy", Set.of(EGGS));

    private final String label;
    private final Set<FoodTag> forbidden;

    FoodRule(String label, Set<FoodTag> forbidden) {
        this.label = label;
        this.forbidden = forbidden;
    }

    public String label() {
        return label;
    }

    public Set<FoodTag> forbidden() {
        return forbidden;
    }
}
