package app.fitnesscoach.training.session;

import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.machine.MachineService.MachineView;
import app.fitnesscoach.training.session.DoubleProgression.Target;
import app.fitnesscoach.training.routine.Area;
import app.fitnesscoach.training.routine.Phase;
import app.fitnesscoach.training.session.CardioPlanner.CardioPlan;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
            @NotNull @DecimalMin("-200") @DecimalMax("500") BigDecimal weightKg,
            @Min(0) @Max(100) int reps,
            @Min(0) @Max(10) Integer rir,
            @DecimalMin("0") @DecimalMax("50") BigDecimal addonKg,
            SetType type,
            Sides sides,
            @Min(0) @Max(100) Integer otherSideReps,
            @Min(1) @Max(30) Integer pauseSeconds,
            @Min(1) @Max(1800) Integer holdSeconds,
            @Size(max = 8) List<@NotNull @Valid Drop> drops,
            @Min(0) @Max(3600) Integer restSeconds,
            Boolean restEstimated) {

        SetDetails details() {
            return new SetDetails(weightKg, reps, rir, addonKg, type, sides, otherSideReps, pauseSeconds, holdSeconds,
                    drops);
        }
    }

    /** What a person changes about an exercise while training, kept in their program. Null leaves it as it is. */
    public record SlotSettingsRequest(
            @Min(0) @Max(600) Integer restSeconds,
            @DecimalMin("0") @DecimalMax("50") BigDecimal weightStepKg) {
    }

    /** A null machine means "not noted". */
    public record MachineChoiceRequest(UUID machineId) {
    }

    public record SwapRequest(@NotNull UUID slotId, @NotBlank String exerciseId, Boolean permanent) {
    }

    public record BlocksRequest(BlockStatus mobility, BlockStatus stretching, BlockStatus cardio) {
    }

    /** Which drills of one part are done: the whole list each time. */
    public record DrillsRequest(@NotNull Phase phase, @NotNull @Size(max = 12) List<@NotBlank String> done) {
    }

    /** A null area follows the exercises again. */
    public record AreaRequest(Area area) {
    }

    public record LastMealRequest(@NotNull LastMeal lastMeal) {
    }

    public record SetView(UUID id, int setNumber, BigDecimal weightKg, int reps, Integer rir, Integer restSeconds,
                          boolean restEstimated, SetType type, Sides sides, UUID machineId, BigDecimal addonKg,
                          Integer otherSideReps, Integer pauseSeconds, Integer holdSeconds, List<Drop> drops) {
    }

    public record LastTime(LocalDate date, String exerciseName, List<SetView> sets) {
    }

    /** Where the exercise was last done when it was on another machine: a guide only, the numbers don't compare. */
    public record ElsewhereView(LocalDate date, String machineName, List<SetView> sets) {
    }

    /**
     * The exercise next to an earlier session on the same machine.
     *
     * @param sameConditions false when there was no session at about this time of day and this long after a meal
     */
    public record ComparisonView(LocalDate date, DayPart dayPart, LastMeal lastMeal, boolean sameConditions,
                                 Comparison.Verdict verdict, String headline, String detail,
                                 List<Comparison.Metric> metrics) {
    }

    /**
     * One exercise in the session. {@code lastTime} is this exercise's own last session on the same machine;
     * {@code slotLastTime} is the last time this program slot was trained with a different exercise (after a swap).
     * Once the session is finished, {@code next} is the target that follows from it, unless the exercise was done again
     * since, and {@code bestSetId} is the set that beat every session before.
     */
    public record SessionExercise(UUID slotId, Exercise exercise, Exercise plannedExercise, boolean swapped,
                                  int sets, int repMin, int repMax, Integer restSeconds,
                                  BigDecimal weightStepKg, Target target,
                                  LastTime lastTime, LastTime slotLastTime, List<SetView> logged, boolean timed,
                                  MachineView machine, ElsewhereView elsewhere, ComparisonView comparison, Target next, UUID bestSetId) {
    }

    /** @param reps null when the drill is done for time; {@code seconds} is the whole drill, both sides */
    public record PlannedDrill(String id, String name, String cue, List<String> steps, String feel, Integer reps,
                               int holdSeconds, boolean perSide, int seconds, boolean inMinimum, boolean done) {
    }

    public record RoutinePlan(List<PlannedDrill> drills, int fullSeconds, int minimumSeconds, boolean custom) {
    }

    /** The warm-up or the stretches. */
    public record RoutineBlock(RoutinePlan plan, BlockStatus status) {
    }

    public record CardioBlock(boolean planned, CardioPlan plan, BlockStatus status) {
    }

    public record TogetherView(UUID id, List<String> partners) {
    }

    public record SessionView(UUID id, LocalDate date, String dayName, UUID programDayId, TimeSlot timeSlot,
                              DayPart dayPart, LastMeal lastMeal, boolean finished, Instant startedAt, Instant finishedAt, Block leadWith,
                              TogetherView together, Area area, RoutineBlock mobility, RoutineBlock stretching,
                              CardioBlock cardio,
                              List<SessionExercise> exercises, long totalWeightKg) {
    }

    public record SessionSummary(UUID id, LocalDate date, String dayName, TimeSlot timeSlot, boolean finished,
                                 int setCount, BlockStatus mobility, boolean cardioPlanned, BlockStatus cardio,
                                 boolean together) {
    }

    /** One session's sets on one machine. The machine is null when it wasn't noted. */
    public record HistoryEntry(LocalDate date, String dayName, UUID machineId, String machineName, List<SetView> sets,
                               BigDecimal estimatedOneRepMaxKg) {
    }
}
