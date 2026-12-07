package app.fitnesscoach.food.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

/** A recipe read from a web page's text, word for word. Ingredient lines are parsed by Java afterwards. */
public record AiRecipePage(
        @JsonPropertyDescription("The recipe's name as written, or empty if the page holds no recipe") String name,
        @JsonPropertyDescription("Ingredient lines exactly as written on the page, one per item") List<String> ingredients,
        @JsonPropertyDescription("Cooking steps as written") List<String> steps,
        @JsonPropertyDescription("Servings as written, e.g. '4', or empty") String servings) {
}
