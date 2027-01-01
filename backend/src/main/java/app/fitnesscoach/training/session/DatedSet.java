package app.fitnesscoach.training.session;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** A working set in reps with its session's date and slot, for progress charts. */
public record DatedSet(UUID sessionId, LocalDate date, TimeSlot slot, String exerciseId, UUID machineId,
                       Sides sides, BigDecimal weightKg, int reps) {
}
