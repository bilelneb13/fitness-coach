package app.fitnesscoach.food.plan;

import app.fitnesscoach.food.catalog.Unit;
import app.fitnesscoach.food.nutrition.Macros;
import app.fitnesscoach.food.nutrition.MealTiming.Tip;
import app.fitnesscoach.food.nutrition.MealType;
import app.fitnesscoach.food.nutrition.OutsideMeal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class PlanViews {

    private PlanViews() {
    }

    // ---- requests ----

    public record PortionRequest(@NotNull UUID memberId, @NotNull LocalDate date, @NotNull MealType meal) {
    }

    public record CookRequest(@NotNull UUID recipeId, @NotNull CookMode mode, @NotNull LocalDate cookDate,
                              @DecimalMin("0.25") @DecimalMax("20") BigDecimal scale,
                              @NotEmpty @Size(max = 21) List<@Valid PortionRequest> portions) {
    }

    public record UnitsRequest(@DecimalMin("1") @DecimalMax("200") BigDecimal totalUnits,
                               @Size(max = 30) String unitName) {
    }

    /** A rough replacement: a preset meal out with a size, or numbers typed in. */
    public record Estimate(OutsideMeal preset, OutsideMeal.Size size, @Size(max = 120) String label,
                           @DecimalMin("0") @DecimalMax("5000") BigDecimal kcal,
                           @DecimalMin("0") @DecimalMax("500") BigDecimal protein,
                           @DecimalMin("0") @DecimalMax("800") BigDecimal carbs,
                           @DecimalMin("0") @DecimalMax("400") BigDecimal fat) {
    }

    public record StatusRequest(@NotNull PortionStatus status, @Valid Estimate replacement) {
    }

    public record ExtraRequest(@NotNull LocalDate date, @NotNull MealType meal, String foodId,
                               @DecimalMin("0") @DecimalMax("5000") BigDecimal quantity, Unit unit,
                               @Valid Estimate estimate) {
    }

    // ---- views ----

    public record PortionPreview(UUID memberId, String memberName, LocalDate date, MealType meal, BigDecimal share,
                                 Macros macros, BigDecimal budgetKcal) {
    }

    public record CookPreview(BigDecimal scale, Macros pot, List<PortionPreview> portions, BigDecimal spare,
                              boolean potTooSmall, List<String> blockers, List<String> notes) {
    }

    public record PortionLine(UUID id, UUID cookId, UUID recipeId, String recipeName, CookMode mode,
                              UUID memberId, String memberName, LocalDate date, MealType meal, BigDecimal share,
                              BigDecimal units, String unitName, Macros planned, PortionStatus status,
                              Macros counted, String replacementLabel) {
    }

    public record CookSummary(UUID id, UUID recipeId, String recipeName, CookMode mode, LocalDate cookDate,
                              BigDecimal scale, BigDecimal spare, BigDecimal totalUnits, String unitName,
                              List<PortionLine> portions) {
    }

    public record MemberRef(UUID id, String name, boolean me) {
    }

    public record WeekView(LocalDate start, LocalDate end, List<MemberRef> members, List<CookSummary> cooks,
                           List<PortionLine> portions) {
    }

    public record ExtraLine(UUID id, MealType meal, ExtraKind kind, String label, Macros macros) {
    }

    public record Targets(Integer kcal, Integer protein, Integer carbs, Integer fat) {
    }

    public record WheySuggestion(int scoops, Macros macros) {
    }

    public record DayView(LocalDate date, boolean countsAsEaten, Targets targets, List<PortionLine> portions,
                          List<ExtraLine> extras, Macros total, Macros remaining, List<Tip> tips,
                          WheySuggestion whey, boolean onPlan) {
    }

    public record PresetView(OutsideMeal key, String label, Macros normal) {
    }
}
