package app.fitnesscoach.training.session;

import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.session.DoubleProgression.Target;
import app.fitnesscoach.training.session.WarmupPlanner.CardioPlan;
import app.fitnesscoach.training.session.WarmupPlanner.MobilityPlan;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Request and response shapes for training sessions. */
public final class SessionViews {

    private SessionViews() {
    }

    public record StartRequest(UUID programDayId, TimeSlot timeSlot, LocalDate date, UUID togetherId) {
    }

    public record SetRequest(
            UUID slotId,
            @NotBlank String exerciseId,
            @NotNull @DecimalMin("0") @DecimalMax("500") BigDecimal weightKg,
            @Min(0) @Max(100) int reps,
            @Min(0) @Max(10) Integer rir,
            @Min(0) @Max(3600) Integer restSeconds,
            Boolean restEstimated) {
    }

    /** What a person changes about an exercise while training, kept in their program. Null leaves it as it is. */
    public record SlotSettingsRequest(
            @Min(0) @Max(600) Integer restSeconds,
            @DecimalMin("0") @DecimalMax("50") BigDecimal weightStepKg) {
    }

    public record SetUpdate(
            @NotNull @DecimalMin("0") @DecimalMax("500") BigDecimal weightKg,
            @Min(0) @Max(100) int reps,
            @Min(0) @Max(10) Integer rir) {
    }

    public record SwapRequest(@NotNull UUID slotId, @NotBlank String exerciseId, Boolean permanent) {
    }

    public record BlocksRequest(BlockStatus mobility, BlockStatus cardio) {
    }

    public record SlotRequest(@NotNull TimeSlot timeSlot) {
    }

    public record SetView(UUID id, int setNumber, BigDecimal weightKg, int reps, Integer rir, Integer restSeconds,
                          boolean restEstimated) {
    }

    public record LastTime(LocalDate date, String exerciseName, List<SetView> sets) {
    }

    /**
     * One exercise in the session. {@code lastTime} is this exercise's own last session, wherever it was done;
     * {@code slotLastTime} is the last time this program slot was trained with a different exercise (after a swap).
     */
    public record SessionExercise(UUID slotId, Exercise exercise, Exercise plannedExercise, boolean swapped,
                                  int sets, int repMin, int repMax, Integer restSeconds,
                                  BigDecimal weightStepKg, Target target,
                                  LastTime lastTime, LastTime slotLastTime, List<SetView> logged) {
    }

    public record MobilityBlock(MobilityPlan plan, BlockStatus status) {
    }

    public record CardioBlock(boolean planned, CardioPlan plan, BlockStatus status) {
    }

    public record TogetherView(UUID id, List<String> partners) {
    }

    public record SessionView(UUID id, LocalDate date, String dayName, UUID programDayId, TimeSlot timeSlot,
                              boolean finished, Instant startedAt, Instant finishedAt, Block leadWith,
                              TogetherView together, MobilityBlock mobility, CardioBlock cardio,
                              List<SessionExercise> exercises) {
    }

    public record SessionSummary(UUID id, LocalDate date, String dayName, TimeSlot timeSlot, boolean finished,
                                 int setCount, BlockStatus mobility, boolean cardioPlanned, BlockStatus cardio,
                                 boolean together) {
    }

    public record HistoryEntry(LocalDate date, String dayName, List<SetView> sets, BigDecimal estimatedOneRepMaxKg) {
    }
}
