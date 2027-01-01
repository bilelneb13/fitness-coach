package app.fitnesscoach.training.routine;

import java.util.List;

/**
 * One warm-up drill or stretch, explained for someone who has never done it. The app has two photos for each,
 * the start and the end of the movement, named after the id.
 *
 * @param cue     the one thing to remember
 * @param steps   how to do it, in order
 * @param feel    where it should be felt
 * @param reps    how many, or null when it is done for time
 * @param seconds how long, per side when {@code perSide}; an estimate for drills counted in reps
 */
public record Drill(String id, String name, Phase phase, String cue, List<String> steps, String feel,
                    Integer reps, int seconds, boolean perSide) {

    public int totalSeconds() {
        return perSide ? seconds * 2 : seconds;
    }
}
