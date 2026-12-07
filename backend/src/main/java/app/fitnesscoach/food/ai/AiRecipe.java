package app.fitnesscoach.food.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

/**
 * A recipe as Claude proposes it: foods from the list it was given, in grams. It carries no calories or macros;
 * those are always computed in Java from the food table.
 */
public record AiRecipe(
        @JsonPropertyDescription("Short recipe name") String name,
        @JsonPropertyDescription("One sentence on why it fits these two people") String why,
        @JsonPropertyDescription("True if it keeps well in the fridge for 3-4 days of lunch boxes")
        boolean batchFriendly,
        @JsonPropertyDescription("Ingredients for the whole pot") List<Ingredient> ingredients,
        @JsonPropertyDescription("Short cooking steps") List<String> steps) {

    public record Ingredient(
            @JsonPropertyDescription("A food id from the provided list, exactly as written") String foodId,
            @JsonPropertyDescription("Grams for the whole pot, as bought (dry pasta, raw meat)") int grams) {
    }

    public record Batch(List<AiRecipe> recipes) {
    }
}
