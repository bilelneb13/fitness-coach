package app.fitnesscoach.coach;

/** Writes the weekly note's words. The real one calls Claude; tests use a fake. */
public interface CoachWriter {

    boolean available();

    /** @return the note, or null if the service didn't answer */
    String write(String systemPrompt, String userPrompt);
}
