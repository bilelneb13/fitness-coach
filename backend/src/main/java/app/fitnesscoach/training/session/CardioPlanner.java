package app.fitnesscoach.training.session;

import java.util.List;

/** The cardio finisher: 10–15 minutes, minimum version 5. */
public final class CardioPlanner {

    private static final int FULL_MINUTES = 12;
    private static final int MINIMUM_MINUTES = 5;

    public record CardioPlan(int fullMinutes, int minimumMinutes, List<String> options, String guidance) {
    }

    private CardioPlanner() {
    }

    public static CardioPlan cardio() {
        return new CardioPlan(FULL_MINUTES, MINIMUM_MINUTES,
                List.of("Incline treadmill walk", "Bike", "Rower", "Stair climber"),
                "Easy to moderate pace: you can still talk in short sentences.");
    }
}
