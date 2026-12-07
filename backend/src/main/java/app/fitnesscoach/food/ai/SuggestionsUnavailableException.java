package app.fitnesscoach.food.ai;

/** AI is not set up, or the AI service failed. Answered as 503: everything else keeps working. */
public class SuggestionsUnavailableException extends RuntimeException {
    public SuggestionsUnavailableException(String message) {
        super(message);
    }
}
