package app.fitnesscoach.training.session;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * What a workout was done under: the time of day and the last meal. A fasted morning and an afternoon after lunch
 * are not a fair comparison.
 *
 * @param startedAt the local time it started, or null for a workout entered on another day
 * @param lastMeal  null when the person didn't say
 */
public record Conditions(DayPart part, LocalTime startedAt, LastMeal lastMeal) {

    private static final long CLOSE_MINUTES = 180;

    public static Conditions of(WorkoutSession s, ZoneId zone) {
        ZonedDateTime started = s.getStartedAt().atZone(zone);
        LocalDate day = started.toLocalDate();
        if (day.equals(s.getDate())) {
            return new Conditions(DayPart.of(started.toLocalTime()), started.toLocalTime(), s.getLastMeal());
        }
        return new Conditions(s.getTimeSlot() == TimeSlot.EVENING ? DayPart.EVENING : DayPart.MORNING, null,
                s.getLastMeal());
    }

    /** About the same time of day, and a last meal at most one step apart. A meal nobody noted fits any but fasted. */
    public boolean similarTo(Conditions other) {
        boolean time = part == other.part || (startedAt != null && other.startedAt != null
                && Duration.between(startedAt, other.startedAt).abs().toMinutes() <= CLOSE_MINUTES);
        return time && mealsAreClose(lastMeal, other.lastMeal);
    }

    private static boolean mealsAreClose(LastMeal a, LastMeal b) {
        if (a == LastMeal.FASTED || b == LastMeal.FASTED) {
            return a == b;
        }
        return a == null || b == null || Math.abs(a.ordinal() - b.ordinal()) <= 1;
    }
}
