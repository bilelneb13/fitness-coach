package app.fitnesscoach.food.plan;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.food.nutrition.OutsideMeal;
import app.fitnesscoach.food.plan.PlanViews.CookPreview;
import app.fitnesscoach.food.plan.PlanViews.CookRequest;
import app.fitnesscoach.food.plan.PlanViews.CookSummary;
import app.fitnesscoach.food.plan.PlanViews.DayView;
import app.fitnesscoach.food.plan.PlanViews.ExtraLine;
import app.fitnesscoach.food.plan.PlanViews.ExtraRequest;
import app.fitnesscoach.food.plan.PlanViews.PortionLine;
import app.fitnesscoach.food.plan.PlanViews.PresetView;
import app.fitnesscoach.food.plan.PlanViews.StatusRequest;
import app.fitnesscoach.food.plan.PlanViews.UnitsRequest;
import app.fitnesscoach.food.plan.PlanViews.WeekView;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/food")
public class PlanController {

    private final PlanService plan;

    public PlanController(PlanService plan) {
        this.plan = plan;
    }

    /** The household's week (Monday to Sunday) containing the given date. */
    @GetMapping("/week")
    public WeekView week(CurrentMember me, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return plan.week(me.id(), date);
    }

    /** How a pot would be split, without saving anything. */
    @PostMapping("/cooks/preview")
    public CookPreview preview(CurrentMember me, @Valid @RequestBody CookRequest body) {
        return plan.preview(me.id(), body);
    }

    @PostMapping("/cooks")
    @ResponseStatus(HttpStatus.CREATED)
    public CookSummary create(CurrentMember me, @Valid @RequestBody CookRequest body) {
        return plan.create(me.id(), body);
    }

    @PutMapping("/cooks/{id}/units")
    public CookSummary units(CurrentMember me, @PathVariable UUID id, @Valid @RequestBody UnitsRequest body) {
        return plan.setUnits(me.id(), id, body.totalUnits(), body.unitName());
    }

    @DeleteMapping("/cooks/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(CurrentMember me, @PathVariable UUID id) {
        plan.delete(me.id(), id);
    }

    /** Your own day: portions, extras, totals against your targets, timing tips. */
    @GetMapping("/day/{date}")
    public DayView day(CurrentMember me, @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return plan.day(me.id(), date);
    }

    /** Declare a change to a planned portion: more, less, skipped, swapped, ate out, or back to planned. */
    @PutMapping("/portions/{id}")
    public PortionLine declare(CurrentMember me, @PathVariable UUID id, @Valid @RequestBody StatusRequest body) {
        return plan.declare(me.id(), id, body.status(), body.replacement());
    }

    @PostMapping("/extras")
    @ResponseStatus(HttpStatus.CREATED)
    public ExtraLine addExtra(CurrentMember me, @Valid @RequestBody ExtraRequest body) {
        return plan.addExtra(me.id(), body);
    }

    @PostMapping("/day/{date}/whey")
    @ResponseStatus(HttpStatus.CREATED)
    public ExtraLine addWhey(CurrentMember me,
                             @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return plan.addSuggestedWhey(me.id(), date);
    }

    @DeleteMapping("/extras/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExtra(CurrentMember me, @PathVariable UUID id) {
        plan.deleteExtra(me.id(), id);
    }

    @GetMapping("/outside-meals")
    public List<PresetView> presets() {
        return Arrays.stream(OutsideMeal.values())
                .map(o -> new PresetView(o, o.label(), o.estimate(OutsideMeal.Size.NORMAL))).toList();
    }
}
