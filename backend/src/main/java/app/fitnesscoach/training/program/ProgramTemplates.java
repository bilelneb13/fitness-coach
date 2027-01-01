package app.fitnesscoach.training.program;

import app.fitnesscoach.member.Experience;
import java.util.List;
import java.util.Optional;

/**
 * Built-in starting programs. All use double progression rep ranges and pass every check in
 * {@code ProgramAnalyzer} with one rotation a week (secondary work counted as half a set).
 */
public final class ProgramTemplates {

    public record SlotTemplate(String exerciseId, int sets, int repMin, int repMax, int restSeconds) {
    }

    public record DayTemplate(String name, boolean cardioFinisher, List<SlotTemplate> slots) {
    }

    public record Template(String key, String name, String description, int daysPerWeek, List<DayTemplate> days) {
    }

    public static final String UPPER_LOWER = "upper-lower-4";
    public static final String FULL_BODY = "full-body-3";
    public static final String PUSH_PULL_LEGS = "push-pull-legs";

    private static final List<Template> ALL = List.of(
            new Template(UPPER_LOWER, "Upper/lower, 4 days",
                    "Two upper and two lower days a week. Mostly dumbbells and machines, easy to learn and to "
                            + "progress. A good default for building strength while losing fat.",
                    4, List.of(
                    day("Upper A", true,
                            s("dumbbell-bench-press", 4, 8, 12, 120),
                            s("lat-pulldown", 3, 8, 12, 120),
                            s("seated-cable-row", 3, 10, 12, 90),
                            s("dumbbell-shoulder-press", 2, 8, 12, 90),
                            s("dumbbell-lateral-raise", 3, 12, 15, 60),
                            s("triceps-pushdown", 2, 10, 15, 60),
                            s("dumbbell-curl", 2, 10, 15, 60)),
                    day("Lower A", false,
                            s("leg-press", 3, 8, 12, 120),
                            s("dumbbell-romanian-deadlift", 3, 8, 12, 120),
                            s("hip-thrust", 3, 8, 12, 90),
                            s("seated-leg-curl", 3, 10, 15, 75),
                            s("standing-calf-raise", 3, 10, 15, 60),
                            s("cable-crunch", 2, 10, 15, 60)),
                    day("Upper B", true,
                            s("incline-dumbbell-press", 4, 8, 12, 120),
                            s("chest-supported-row", 3, 8, 12, 120),
                            s("assisted-pull-up", 3, 6, 10, 120),
                            s("machine-shoulder-press", 2, 8, 12, 90),
                            s("cable-lateral-raise", 2, 12, 15, 60),
                            s("face-pull", 2, 12, 15, 60),
                            s("hammer-curl", 2, 10, 12, 60)),
                    day("Lower B", false,
                            s("bulgarian-split-squat", 3, 8, 12, 90),
                            s("romanian-deadlift", 3, 6, 10, 120),
                            s("leg-extension", 3, 10, 15, 75),
                            s("lying-leg-curl", 3, 10, 15, 75),
                            s("hip-abduction-machine", 2, 12, 20, 60),
                            s("seated-calf-raise", 3, 12, 15, 60)))),
            new Template(FULL_BODY, "Full body, 3 days",
                    "Every muscle three times a week in shorter sessions. Good when the week is busy.",
                    3, List.of(
                    day("Full body A", true,
                            s("back-squat", 3, 6, 10, 150),
                            s("dumbbell-bench-press", 3, 8, 12, 120),
                            s("lat-pulldown", 3, 8, 12, 120),
                            s("seated-leg-curl", 2, 10, 15, 75),
                            s("dumbbell-lateral-raise", 3, 12, 15, 60),
                            s("cable-crunch", 2, 10, 15, 60)),
                    day("Full body B", false,
                            s("romanian-deadlift", 3, 6, 10, 150),
                            s("dumbbell-shoulder-press", 3, 8, 12, 120),
                            s("seated-cable-row", 3, 8, 12, 120),
                            s("leg-press", 2, 10, 15, 90),
                            s("push-up", 2, 8, 15, 60),
                            s("dumbbell-curl", 2, 10, 15, 60),
                            s("triceps-pushdown", 2, 10, 15, 60)),
                    day("Full body C", true,
                            s("hack-squat", 3, 8, 12, 120),
                            s("incline-dumbbell-press", 3, 8, 12, 120),
                            s("chest-supported-row", 3, 8, 12, 120),
                            s("hip-thrust", 3, 8, 12, 90),
                            s("face-pull", 2, 12, 15, 60),
                            s("standing-calf-raise", 3, 10, 15, 60)))),
            new Template(PUSH_PULL_LEGS, "Push/pull/legs",
                    "Three days that rotate: run them once (3 days) or twice (6 days) a week. More exercises "
                            + "per muscle, for experienced lifters.",
                    3, List.of(
                    day("Push", true,
                            s("barbell-bench-press", 3, 6, 10, 150),
                            s("incline-dumbbell-press", 3, 8, 12, 120),
                            s("cable-fly", 2, 10, 15, 60),
                            s("machine-shoulder-press", 2, 8, 12, 90),
                            s("dumbbell-lateral-raise", 3, 12, 15, 60),
                            s("triceps-pushdown", 3, 10, 15, 60),
                            s("overhead-cable-extension", 2, 10, 15, 60)),
                    day("Pull", true,
                            s("pull-up", 3, 6, 10, 150),
                            s("barbell-row", 3, 6, 10, 120),
                            s("seated-cable-row", 2, 10, 12, 90),
                            s("face-pull", 3, 12, 15, 60),
                            s("incline-dumbbell-curl", 2, 10, 15, 60),
                            s("hammer-curl", 2, 10, 12, 60)),
                    day("Legs", false,
                            s("back-squat", 3, 6, 10, 180),
                            s("romanian-deadlift", 3, 6, 10, 150),
                            s("leg-press", 3, 10, 15, 120),
                            s("seated-leg-curl", 3, 10, 15, 75),
                            s("leg-extension", 2, 12, 15, 75),
                            s("standing-calf-raise", 3, 10, 15, 60)))));

    private ProgramTemplates() {
    }

    public static List<Template> all() {
        return ALL;
    }

    public static Optional<Template> find(String key) {
        return ALL.stream().filter(t -> t.key().equals(key)).findFirst();
    }

    public record Recommendation(String templateKey, String reason) {
    }

    /**
     * Each muscle should be trained about twice a week, so the days a week decide. Push/pull/legs reaches that only
     * from five days on, with more exercises than a beginner needs. Sources: docs/research/training-strategies.md.
     *
     * @param experience null when they didn't say
     * @param days       days a week, null when they didn't say
     */
    public static Recommendation recommend(Experience experience, Integer days) {
        if (days == null) {
            return experience == Experience.NEW
                    ? new Recommendation(FULL_BODY, "Three short sessions are a good way to learn the exercises.")
                    : new Recommendation(UPPER_LOWER, "It trains every muscle twice a week.");
        }
        if (days <= 3) {
            return new Recommendation(FULL_BODY, days == 3 ? "With 3 days a week, it trains every muscle each time."
                    : "With so few days, training everything each time works best. The three days take turns.");
        }
        if (days == 4) {
            return new Recommendation(UPPER_LOWER, "With 4 days a week, it trains every muscle twice.");
        }
        return experience == Experience.EXPERIENCED
                ? new Recommendation(PUSH_PULL_LEGS, "With %d days a week, you go through it about twice.".formatted(days))
                : new Recommendation(UPPER_LOWER, "Four good days are enough to grow at your level. Use the others to rest or for cardio.");
    }

    private static DayTemplate day(String name, boolean cardio, SlotTemplate... slots) {
        return new DayTemplate(name, cardio, List.of(slots));
    }

    private static SlotTemplate s(String exerciseId, int sets, int repMin, int repMax, int rest) {
        return new SlotTemplate(exerciseId, sets, repMin, repMax, rest);
    }
}
