package app.fitnesscoach.training.exercise;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** How to do each built-in exercise. The texts are in {@code exercise-guides.txt}, which explains its own format. */
public final class ExerciseGuides {

    private static final String FILE = "/exercise-guides.txt";

    /** @param mistakes the common ones, the exercise's own first */
    public record Guide(List<String> steps, List<String> mistakes) {

        static final Guide NONE = new Guide(List.of(), List.of());
    }

    private static final Map<String, Guide> GUIDES = load();

    private ExerciseGuides() {
    }

    /** Empty for a custom exercise, which nobody has written a guide for. */
    public static Guide of(String exerciseId) {
        return GUIDES.getOrDefault(exerciseId, Guide.NONE);
    }

    static Map<String, Guide> all() {
        return GUIDES;
    }

    private static Map<String, Guide> load() {
        Map<String, Guide> guides = new LinkedHashMap<>();
        List<String> steps = new ArrayList<>();
        List<String> mistakes = new ArrayList<>();
        try (var in = new BufferedReader(new InputStreamReader(
                ExerciseGuides.class.getResourceAsStream(FILE), StandardCharsets.UTF_8))) {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("==")) {
                    steps.clear();
                    mistakes.clear();
                } else if (line.startsWith("> ")) {
                    steps.add(line.substring(2));
                } else if (line.startsWith("! ")) {
                    mistakes.add(line.substring(2));
                } else {
                    String[] idAndText = line.split(": ", 2);
                    String[] firstAndMistake = idAndText[1].split(" \\| ", 2);
                    List<String> ownSteps = new ArrayList<>(List.of(firstAndMistake[0]));
                    ownSteps.addAll(steps);
                    List<String> ownMistakes = new ArrayList<>();
                    if (firstAndMistake.length == 2) {
                        ownMistakes.add(firstAndMistake[1]);
                    }
                    ownMistakes.addAll(mistakes);
                    if (guides.put(idAndText[0], new Guide(List.copyOf(ownSteps), List.copyOf(ownMistakes))) != null) {
                        throw new IllegalStateException("Two guides for " + idAndText[0]);
                    }
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return Map.copyOf(guides);
    }
}
