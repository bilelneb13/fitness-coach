package app.fitnesscoach.training.session;

import app.fitnesscoach.training.exercise.MovementPattern.Region;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds the mobility warm-up (about 5 minutes, minimum version 3) for the regions a day trains, and the
 * cardio finisher (10–15 minutes, minimum version 5).
 */
public final class WarmupPlanner {

    public static final int MOBILITY_FULL_SECONDS = 300;
    public static final int MOBILITY_MINIMUM_SECONDS = 180;
    public static final int CARDIO_FULL_MINUTES = 12;
    public static final int CARDIO_MINIMUM_MINUTES = 5;

    public record Drill(String name, int seconds, String cue) {
    }

    public record PlannedDrill(String name, int seconds, String cue, boolean inMinimum) {
    }

    public record MobilityPlan(List<PlannedDrill> drills, int fullSeconds, int minimumSeconds) {
    }

    public record CardioPlan(int fullMinutes, int minimumMinutes, List<String> options, String guidance) {
    }

    private static final Map<Region, List<Drill>> DRILLS = new EnumMap<>(Map.of(
            Region.LOWER, List.of(
                    new Drill("Ankle knee-to-wall rocks", 60, "30 s each side, knee tracks over the toes"),
                    new Drill("Half-kneeling hip flexor stretch", 60, "30 s each side, squeeze the glute"),
                    new Drill("90/90 hip switches", 60, "Slow, sit tall"),
                    new Drill("Bodyweight squat to stand", 45, "Hold the bottom, push the knees out"),
                    new Drill("Glute bridge", 45, "Pause 2 s at the top"),
                    new Drill("Leg swings", 45, "Front-back then side to side")),
            Region.PUSH, List.of(
                    new Drill("Band pull-aparts", 45, "Arms straight, shoulder blades together"),
                    new Drill("Thoracic rotations (side-lying)", 60, "30 s each side, follow the hand with your eyes"),
                    new Drill("Scapular push-ups", 45, "Let the chest sink, then push the floor away"),
                    new Drill("Wall slides", 45, "Back and forearms on the wall"),
                    new Drill("Doorway pec stretch", 45, "Elbow at shoulder height")),
            Region.PULL, List.of(
                    new Drill("Cat-cow", 45, "Move one vertebra at a time"),
                    new Drill("Dead hang", 30, "Relax the shoulders, then pull them down"),
                    new Drill("Band dislocates", 45, "Wide grip, slow"),
                    new Drill("Thoracic extension on a foam roller", 60, "Hands behind the head, breathe out"),
                    new Drill("Scapular pull-ups", 45, "Arms straight, pull the shoulders down")),
            Region.CORE, List.of(
                    new Drill("Dead bug", 45, "Lower back stays on the floor"),
                    new Drill("Bird dog", 45, "Slow, hips level"))));

    private WarmupPlanner() {
    }

    /** Interleaves drills from each trained region until about 5 minutes; the first 3 minutes are the minimum. */
    public static MobilityPlan mobility(Set<Region> regions) {
        List<Region> order = new ArrayList<>();
        for (Region r : List.of(Region.LOWER, Region.PUSH, Region.PULL, Region.CORE)) {
            if (regions.contains(r)) {
                order.add(r);
            }
        }
        if (order.isEmpty()) {
            order = new ArrayList<>(List.of(Region.LOWER, Region.PUSH, Region.PULL));
        }
        if (!order.contains(Region.CORE)) {
            order.add(Region.CORE); // fills a one-region day up to the full five minutes
        }
        List<PlannedDrill> plan = new ArrayList<>();
        int total = 0;
        for (int round = 0; total < MOBILITY_FULL_SECONDS && round < 6; round++) {
            for (Region r : order) {
                List<Drill> drills = DRILLS.get(r);
                if (round < drills.size() && total < MOBILITY_FULL_SECONDS) {
                    Drill d = drills.get(round);
                    plan.add(new PlannedDrill(d.name(), d.seconds(), d.cue(), total < MOBILITY_MINIMUM_SECONDS));
                    total += d.seconds();
                }
            }
        }
        int minimum = plan.stream().filter(PlannedDrill::inMinimum).mapToInt(PlannedDrill::seconds).sum();
        return new MobilityPlan(plan, total, minimum);
    }

    public static CardioPlan cardio() {
        return new CardioPlan(CARDIO_FULL_MINUTES, CARDIO_MINIMUM_MINUTES,
                List.of("Incline treadmill walk", "Bike", "Rower", "Stair climber"),
                "Easy to moderate pace: you can still talk in short sentences.");
    }
}
