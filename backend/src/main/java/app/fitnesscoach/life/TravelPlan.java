package app.fitnesscoach.life;

import java.util.ArrayList;
import java.util.List;

/**
 * Travel, holidays or a busy week: a reduced plan with minimum versions, so the habit survives. Two short sessions
 * a week keep strength for weeks; protein at every meal keeps muscle; steps are the easy win.
 */
public final class TravelPlan {

    public enum Gym {
        FULL("A normal gym"),
        HOTEL("A small gym with dumbbells"),
        NONE("No gym");

        private final String label;

        Gym(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private TravelPlan() {
    }

    /** @param nextDayExercises the first exercises of your next program day (names), may be empty */
    public static List<String> plan(Gym gym, List<String> nextDayExercises, int stepTarget, boolean fatLoss) {
        List<String> plan = new ArrayList<>();
        plan.add("Aim for 2 short sessions a week (20–30 minutes). That keeps your strength for weeks.");
        plan.add(switch (gym) {
            case FULL -> nextDayExercises.isEmpty() ? "Do the main lifts of your next day, 2 sets each."
                    : "Each session: %s, 2 sets each, warm-up minimum version.".formatted(String.join(", ",
                    nextDayExercises));
            case HOTEL -> "Each session, 3 rounds: goblet squat, dumbbell bench or floor press, one-arm row, dumbbell "
                    + "Romanian deadlift, 8–12 reps.";
            case NONE -> "Each session, 3 rounds: push-ups, split squats, backpack rows, glute bridges, plank. Stop "
                    + "2 reps short of failure.";
        });
        plan.add("Protein at every meal. For meals out, log a rough estimate: it's good enough.");
        plan.add(fatLoss ? "Don't chase the deficit this week: around maintenance is fine. A jump on the scale after "
                + "travel is mostly water and salt." : "Eat normally; the scale may jump from water and salt.");
        plan.add("Steps: %,d a day is the easy win when you're out and about.".formatted(stepTarget));
        plan.add("Never-miss-twice nudges are paused until you're back.");
        return plan;
    }
}
