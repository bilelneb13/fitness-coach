package app.fitnesscoach.training.exercise;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Matches the names people type ("DB bench", "Lat pull-downs") to library exercises. */
public final class ExerciseNames {

    public enum Confidence { EXACT, GUESS, NONE }

    public record Match(Exercise exercise, Confidence confidence) {
        public static final Match NONE = new Match(null, Confidence.NONE);
    }

    private static final double GUESS_THRESHOLD = 0.5;

    private ExerciseNames() {
    }

    public static Match match(String typed, List<Exercise> library) {
        String wanted = normalize(typed);
        if (wanted.isEmpty()) {
            return Match.NONE;
        }
        for (Exercise e : library) {
            if (normalize(e.name()).equals(wanted) || e.aliases().stream().anyMatch(a -> normalize(a).equals(wanted))) {
                return new Match(e, Confidence.EXACT);
            }
        }
        Set<String> wantedTokens = tokens(wanted);
        Exercise best = null;
        double bestScore = 0;
        for (Exercise e : library) {
            double score = similarity(wantedTokens, tokens(normalize(e.name())));
            for (String alias : e.aliases()) {
                score = Math.max(score, similarity(wantedTokens, tokens(normalize(alias))));
            }
            if (score > bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return bestScore >= GUESS_THRESHOLD ? new Match(best, Confidence.GUESS) : Match.NONE;
    }

    /** Lower case, no accents or punctuation, common abbreviations expanded, plurals made singular. */
    static String normalize(String s) {
        String ascii = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String cleaned = ascii.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim()
                .replaceAll("\\b(pull|push|chin|step) (up|down)s?\\b", "$1$2")
                .replaceAll("\\b(pull|push|chin|step)(up|down)s\\b", "$1$2");
        return Arrays.stream(cleaned.split(" "))
                .filter(w -> !w.isEmpty())
                .map(ExerciseNames::canonicalWord)
                .collect(Collectors.joining(" "));
    }

    private static String canonicalWord(String w) {
        return switch (w) {
            case "db", "dbs", "dumbbells" -> "dumbbell";
            case "bb" -> "barbell";
            case "presses" -> "press";
            case "raises" -> "raise";
            case "curls" -> "curl";
            case "rows" -> "row";
            case "extensions" -> "extension";
            case "flyes", "flys", "flye" -> "fly";
            case "squats" -> "squat";
            case "lunges" -> "lunge";
            case "deadlifts" -> "deadlift";
            case "tricep" -> "triceps";
            case "bicep" -> "biceps";
            default -> w;
        };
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
