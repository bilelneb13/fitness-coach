package app.fitnesscoach.food.catalog;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Matches the food names people type ("2 chopped onions", "blanc de poulet") to foods in the library. */
public final class FoodNames {

    public enum Confidence { EXACT, GUESS, NONE }

    public record Match(Food food, Confidence confidence) {
        public static final Match NONE = new Match(null, Confidence.NONE);
    }

    private static final double GUESS_THRESHOLD = 0.5;

    /** Words that describe preparation or size, not the food. */
    private static final Set<String> FILLER = Set.of("fresh", "diced", "sliced", "minced", "grated",
            "large", "small", "medium", "big", "raw", "of", "a", "an", "the", "some", "finely", "roughly", "boneless",
            "skinless", "frozen", "to", "taste", "pinch", "handful", "de", "d", "du", "des", "la", "le", "les",
            "organic", "bio", "halal", "and", "or", "for", "cooking", "peeled", "dried");

    private FoodNames() {
    }

    public static Match match(String typed, List<Food> library) {
        String wanted = normalize(typed);
        if (wanted.isEmpty()) {
            return Match.NONE;
        }
        for (Food f : library) {
            if (normalize(f.name()).equals(wanted) || f.aliases().stream().anyMatch(a -> normalize(a).equals(wanted))) {
                return new Match(f, Confidence.EXACT);
            }
        }
        Set<String> wantedTokens = tokens(wanted);
        Food best = null;
        double bestScore = 0;
        for (Food f : library) {
            double score = similarity(wantedTokens, tokens(normalize(f.name())));
            for (String alias : f.aliases()) {
                score = Math.max(score, similarity(wantedTokens, tokens(normalize(alias))));
            }
            if (score > bestScore) {
                bestScore = score;
                best = f;
            }
        }
        return bestScore >= GUESS_THRESHOLD ? new Match(best, Confidence.GUESS) : Match.NONE;
    }

    /** Lower case, no accents, punctuation or filler words, simple plurals made singular. */
    public static String normalize(String s) {
        String ascii = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String cleaned = ascii.toLowerCase(Locale.ROOT).replaceAll("\\(.*?\\)", " ").replaceAll("[^a-z0-9%]+", " ")
                .trim();
        return Arrays.stream(cleaned.split(" "))
                .filter(w -> !w.isEmpty() && !FILLER.contains(w))
                .map(FoodNames::singular)
                .collect(Collectors.joining(" "));
    }

    private static String singular(String w) {
        if (w.length() > 4 && w.endsWith("oes")) {
            return w.substring(0, w.length() - 2); // tomatoes, potatoes
        }
        if (w.length() > 3 && w.endsWith("s") && !w.endsWith("ss") && !w.endsWith("us")) {
            return w.substring(0, w.length() - 1);
        }
        return w;
    }

    private static Set<String> tokens(String normalized) {
        return new HashSet<>(Arrays.asList(normalized.split(" ")));
    }

    private static double similarity(Set<String> a, Set<String> b) {
        Set<String> union = new HashSet<>(a);
        union.addAll(b);
        Set<String> common = new HashSet<>(a);
        common.retainAll(b);
        return union.isEmpty() ? 0 : (double) common.size() / union.size();
    }
}
