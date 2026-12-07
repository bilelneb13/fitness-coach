package app.fitnesscoach.food.ai;

/** Reads meals and recipe pages with Claude. Tests use a fake. */
public interface FoodReader {

    boolean available();

    /** @param image JPEG, PNG or WebP bytes, or null; mediaType like "image/jpeg" */
    AiMeal meal(String systemPrompt, String text, byte[] image, String mediaType);

    AiRecipePage recipePage(String systemPrompt, String pageText);
}
