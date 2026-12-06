package app.fitnesscoach.training.program;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads a program typed or pasted as plain text, one exercise per line:
 *
 * <pre>
 * Day 1 - Push
 * Bench press 4x6-8
 * Incline dumbbell press: 3 x 8–12, rest 2 min
 * Lateral raise 3 sets of 15
 * </pre>
 *
 * Any line without a "sets x reps" part starts a new day. Pure and deterministic; matching names to
 * the exercise library happens afterwards.
 */
public final class ProgramTextParser {

    public record ParsedExercise(String line, String name, int sets, int repMin, int repMax, Integer restSeconds) {
    }

    public record ParsedDay(String name, List<ParsedExercise> exercises) {
    }

    public record ParsedProgram(String name, List<ParsedDay> days, List<String> skippedLines) {
    }

    private static final String RANGE = "(?<min>\\d{1,3})(?:\\s*(?:-|–|—|to)\\s*(?<max>\\d{1,3}))?";
    private static final Pattern SETS_X_REPS = Pattern.compile(
            "^(?<name>.+?)[\\s:,\\-–—]+(?<sets>\\d{1,2})\\s*[x×*]\\s*" + RANGE + "(?<rest>.*)$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SETS_OF_REPS = Pattern.compile(
            "^(?<name>.+?)[\\s:,\\-–—]+(?<sets>\\d{1,2})\\s*sets?\\s*(?:of|x|×)?\\s*" + RANGE + "(?<rest>.*)$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern BULLET = Pattern.compile("^\\s*(?:[-*•·]+|\\d{1,2}[.)])\\s*");
    private static final Pattern MINUTES = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(?:min|mins|minutes|m|')(?![a-z])",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SECONDS = Pattern.compile("(\\d+)\\s*(?:s|sec|secs|seconds|\")(?![a-z])",
            Pattern.CASE_INSENSITIVE);

    private ProgramTextParser() {
    }

    public static ParsedProgram parse(String text) {
        List<String> lines = text == null ? List.of() : text.lines().map(String::strip).toList();
        List<ParsedDay> days = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        String programName = null;
        String dayName = null;
        List<ParsedExercise> current = new ArrayList<>();
        boolean sawAnything = false;

        for (String raw : lines) {
            if (raw.isEmpty() || raw.startsWith("//")) {
                continue;
            }
            String line = BULLET.matcher(raw).replaceFirst("").strip();
            ParsedExercise exercise = parseExercise(raw, line);
            if (exercise != null) {
                current.add(exercise);
            } else if (looksLikeExerciseWithoutSets(line)) {
                skipped.add(raw);
            } else {
                String header = line.replaceAll("^#+\\s*", "").replaceAll("[:\\s]+$", "");
                if (header.length() > 60) {
                    header = header.substring(0, 60);
                }
                if (!current.isEmpty()) {
                    days.add(new ParsedDay(dayName(dayName, days.size()), current));
                    current = new ArrayList<>();
                } else if (!sawAnything && dayName != null) {
                    // Two headers before any exercise: the first one names the program.
                    programName = dayName;
                }
                dayName = header;
            }
            sawAnything = sawAnything || exercise != null;
        }
        if (!current.isEmpty()) {
            days.add(new ParsedDay(dayName(dayName, days.size()), current));
        }
        return new ParsedProgram(programName, days, skipped);
    }

    private static String dayName(String header, int index) {
        return header == null || header.isBlank() ? "Day " + (index + 1) : header;
    }

    private static ParsedExercise parseExercise(String raw, String line) {
        Matcher m = SETS_X_REPS.matcher(line);
        if (!m.matches()) {
            m = SETS_OF_REPS.matcher(line);
            if (!m.matches()) {
                return null;
            }
        }
        String name = m.group("name").strip().replaceAll("[\\s:,\\-–—]+$", "");
        int sets = Integer.parseInt(m.group("sets"));
        int min = Integer.parseInt(m.group("min"));
        int max = m.group("max") == null ? min : Integer.parseInt(m.group("max"));
        if (name.isEmpty() || sets < 1 || sets > 10 || min < 1 || max > 50 || max < min) {
            return null;
        }
        return new ParsedExercise(raw, name, sets, min, max, rest(m.group("rest")));
    }

    private static Integer rest(String tail) {
        if (tail == null || tail.isBlank()) {
            return null;
        }
        Matcher minutes = MINUTES.matcher(tail);
        if (minutes.find()) {
            double value = Double.parseDouble(minutes.group(1).replace(',', '.'));
            return (int) Math.round(value * 60);
        }
        Matcher seconds = SECONDS.matcher(tail);
        if (seconds.find()) {
            return Integer.parseInt(seconds.group(1));
        }
        return null;
    }

    /** A line with digits but no readable sets x reps, such as "Bench press heavy 5": tell the user. */
    private static boolean looksLikeExerciseWithoutSets(String line) {
        return line.matches(".*[a-zA-Z].*\\d+\\s*[x×*]\\s*.*") && !line.toLowerCase().startsWith("day");
    }
}
