package app.fitnesscoach.training.session;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** A logged set with its session's date and slot, for progress charts. */
public record DatedSet(UUID sessionId, LocalDate date, TimeSlot slot, String exerciseId, BigDecimal weightKg,
                       int reps) {
}
