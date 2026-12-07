package app.fitnesscoach.food.ai;

import java.util.List;

/** Something that proposes recipes from a prompt. The real one calls Claude; tests use a fake. */
public interface RecipeSuggester {

    boolean available();

    List<AiRecipe> suggest(String systemPrompt, String userPrompt);
}
