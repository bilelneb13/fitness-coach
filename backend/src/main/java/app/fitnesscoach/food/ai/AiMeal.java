package app.fitnesscoach.food.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

/**
 * A meal as Claude reads it from a description or a photo: foods from the list with estimated grams, or typical
 * restaurant dishes with a number of portions. No calories: Java computes them.
 */
public record AiMeal(
        @JsonPropertyDescription("Short name of the meal, e.g. 'Poke bowl with salmon'") String label,
        @JsonPropertyDescription("The components") List<Item> items,
        @JsonPropertyDescription("One short sentence on what was hard to judge, or empty") String doubt) {

    public record Item(
            @JsonPropertyDescription("A food id from the food list, or empty when using a dish") String foodId,
            @JsonPropertyDescription("Estimated grams as eaten, when foodId is set; else 0") int grams,
            @JsonPropertyDescription("A dish key from the dish list, or empty when using a food") String dish,
            @JsonPropertyDescription("How many typical portions of that dish, e.g. 1 or 0.5; else 0") double portions) {
    }
}
