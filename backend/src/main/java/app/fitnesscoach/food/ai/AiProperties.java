package app.fitnesscoach.food.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Claude API settings under {@code coach.ai.*}. {@code model} writes suggestions, notes and injury explanations;
 * {@code fastModel}, a cheaper one, reads meal descriptions, photos and recipe pages. Without an API key the app works fully; only AI recipe
 * suggestions answer that AI is not set up.
 */
@ConfigurationProperties(prefix = "coach.ai")
public record AiProperties(String apiKey, String model, String fastModel) {

    public AiProperties {
        if (model == null || model.isBlank()) {
            model = "claude-opus-5-5";
        }
        if (fastModel == null || fastModel.isBlank()) {
            fastModel = "claude-haiku-5-5";
        }
    }

    public boolean configured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
