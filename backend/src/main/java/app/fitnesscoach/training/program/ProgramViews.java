package app.fitnesscoach.training.program;

import app.fitnesscoach.training.exercise.Exercise;
import app.fitnesscoach.training.exercise.ExerciseNames;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Request and response shapes for programs. */
public final class ProgramViews {

    private ProgramViews() {
    }

    public record SlotInput(
            UUID id,
            @NotBlank String exerciseId,
            @Min(1) @Max(10) int sets,
            @Min(1) @Max(50) int repMin,
            @Min(1) @Max(50) int repMax,
            @Min(0) @Max(600) Integer restSeconds,
            @DecimalMin("0") @DecimalMax("20") BigDecimal weightStepKg,
            @Size(max = 200) String notes) {
    }

    public record DayInput(
            UUID id,
            @NotBlank @Size(max = 60) String name,
            Boolean cardioFinisher,
            @NotEmpty @Size(max = 15) List<@Valid SlotInput> slots) {

        public boolean cardio() {
            return Boolean.TRUE.equals(cardioFinisher);
        }
    }

    public record ProgramInput(
            @NotBlank @Size(max = 80) String name,
            @NotEmpty @Size(max = 7) List<@Valid DayInput> days) {
    }

    public record SlotView(UUID id, Exercise exercise, int sets, int repMin, int repMax, Integer restSeconds,
                           BigDecimal weightStepKg, String notes) {
    }

    public record DayView(UUID id, int position, String name, boolean cardioFinisher, List<SlotView> slots) {
    }

    /**
     * @param weeklySets hard sets per muscle group for one rotation of the days; secondary work counts half
     */
    public record ProgramView(UUID id, String name, ProgramSource source, String templateKey, List<DayView> days,
                              Map<String, Double> weeklySets, long pendingProposals) {
    }

    public record TemplateView(String key, String name, String description, int daysPerWeek,
                               List<TemplateDayView> days) {
    }

    public record TemplateDayView(String name, boolean cardioFinisher, List<Exercise> exercises) {
    }

    /** The template that fits the person's experience and days a week, and why. */
    public record RecommendationView(String templateKey, String reason) {
    }

    public record ImportRequest(@NotNull @Size(max = 20_000) String text) {
    }

    public record ImportLine(String line, String typedName, Exercise match, ExerciseNames.Confidence confidence,
                             int sets, int repMin, int repMax, Integer restSeconds) {
    }

    public record ImportDay(String name, boolean cardioFinisher, List<ImportLine> exercises) {
    }

    public record ImportPreview(String name, List<ImportDay> days, List<String> skippedLines) {
    }
}
