package app.fitnesscoach.food.recipe;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.food.ai.SuggestionService;
import app.fitnesscoach.food.nutrition.MealType;
import app.fitnesscoach.food.recipe.RecipeViews.ParsePreview;
import app.fitnesscoach.food.recipe.RecipeViews.ParseRequest;
import app.fitnesscoach.food.recipe.RecipeViews.RecipeInput;
import app.fitnesscoach.food.recipe.RecipeViews.RecipeSummary;
import app.fitnesscoach.food.recipe.RecipeViews.RecipeView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Household recipes: shared by both people, invisible to anyone else. */
@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    private final RecipeService recipes;
    private final SuggestionService suggestions;

    public RecipeController(RecipeService recipes, SuggestionService suggestions) {
        this.recipes = recipes;
        this.suggestions = suggestions;
    }

    public record SuggestRequest(MealType meal, @Min(1) @Max(5) Integer days, @Size(max = 300) String note) {
    }

    /**
     * Three AI recipe ideas that fit both people's rules and portion sizes, with macros computed in Java.
     * Nothing is saved; save one with POST /api/recipes (source AI). 503 if AI is not set up.
     */
    @PostMapping("/suggest")
    public SuggestionService.Result suggest(CurrentMember me, @Valid @RequestBody SuggestRequest body) {
        return suggestions.suggest(me.id(), new SuggestionService.Request(body.meal(), body.days(), body.note()));
    }

    @GetMapping
    public List<RecipeSummary> list(CurrentMember me) {
        return recipes.list(me.id());
    }

    @GetMapping("/{id}")
    public RecipeView get(CurrentMember me, @PathVariable UUID id) {
        return recipes.get(me.id(), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RecipeView create(CurrentMember me, @Valid @RequestBody RecipeInput body) {
        return recipes.create(me.id(), body);
    }

    @PutMapping("/{id}")
    public RecipeView update(CurrentMember me, @PathVariable UUID id, @Valid @RequestBody RecipeInput body) {
        return recipes.update(me.id(), id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(CurrentMember me, @PathVariable UUID id) {
        recipes.delete(me.id(), id);
    }

    /** Pasted ingredient lines, matched to foods with macros, to check before saving. Saves nothing. */
    @PostMapping("/parse")
    public ParsePreview parse(CurrentMember me, @Valid @RequestBody ParseRequest body) {
        return recipes.parse(me.id(), body.text());
    }
}
