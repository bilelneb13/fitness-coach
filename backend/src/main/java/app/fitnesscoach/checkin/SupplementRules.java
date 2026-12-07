package app.fitnesscoach.checkin;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;

/** Deterministic rules for the supplement check-offs. */
public final class SupplementRules {

    /** Caffeine's half-life is about 5 hours; within about 8 hours of bed it measurably hurts sleep. */
    public static final Duration CAFFEINE_CUTOFF = Duration.ofHours(8);

    private SupplementRules() {
    }

    /** True when caffeine taken at {@code takenAt} falls within the cutoff before {@code bedtime}. */
    public static boolean caffeineTooLate(LocalTime takenAt, LocalTime bedtime) {
        long minutesUntilBed = Duration.between(takenAt, bedtime).toMinutes();
        if (minutesUntilBed < 0) {
            minutesUntilBed += 24 * 60; // bedtime after midnight
        }
        return minutesUntilBed < CAFFEINE_CUTOFF.toMinutes();
    }

    /**
     * Days in a row with creatine checked, ending today. Today not checked yet does not break the streak:
     * it then ends yesterday.
     */
    public static int creatineStreak(Set<LocalDate> checkedDays, LocalDate today) {
        LocalDate day = checkedDays.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (checkedDays.contains(day)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }
}
