package app.fitnesscoach.food.recipe;

import app.fitnesscoach.food.catalog.FoodNames.Confidence;
import app.fitnesscoach.food.catalog.Unit;
import app.fitnesscoach.food.nutrition.Macros;
import app.fitnesscoach.food.nutrition.MealType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class RecipeViews {

    private RecipeViews() {
    }

    public record IngredientInput(String foodId, @NotNull @DecimalMin("0") @DecimalMax("100000") BigDecimal quantity,
                                  @NotNull Unit unit, @Size(max = 200) String label) {
    }

    public record RecipeInput(@NotBlank @Size(max = 120) String name, Set<MealType> mealTypes, Boolean batchFriendly,
                              @Size(max = 8000) String steps, @Size(max = 2000) String notes,
                              RecipeSource source, @NotNull @Size(max = 60) List<@Valid IngredientInput> ingredients) {
    }

    public record ParseRequest(@NotBlank @Size(max = 10_000) String text) {
    }

    public record IngredientView(String foodId, String foodName, String label, BigDecimal quantity, Unit unit,
                                 String pieceName, BigDecimal grams, Macros macros, String problem) {
    }

    public record ParsedLineView(String text, String foodId, String foodName, Confidence confidence,
                                 BigDecimal quantity, Unit unit, String pieceName, BigDecimal grams, Macros macros,
                                 String problem) {
    }

    public record ParsePreview(List<ParsedLineView> lines, Macros total, List<String> warnings) {
    }

    public record RecipeView(UUID id, String name, Set<MealType> mealTypes, boolean batchFriendly, String steps,
                             String notes, RecipeSource source, List<IngredientView> ingredients, Macros total,
                             BigDecimal totalGrams, int unresolved, List<String> ruleWarnings,
                             List<String> dislikeNotes, String createdBy) {
    }

    public record RecipeSummary(UUID id, String name, Set<MealType> mealTypes, boolean batchFriendly,
                                RecipeSource source, Macros total, BigDecimal proteinPer100Kcal,
                                List<String> ruleWarnings, int unresolved) {
    }
}
