package app.fitnesscoach.training.routine;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.training.routine.RoutineService.RoutineView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Collection;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RoutineController {

    public record RoutineRequest(@NotNull @Size(min = 1, max = 12) List<@NotBlank String> drillIds) {
    }

    private final RoutineService service;

    public RoutineController(RoutineService service) {
        this.service = service;
    }

    @GetMapping("/api/drills")
    public Collection<Drill> drills(CurrentMember me) {
        return DrillCatalog.all();
    }

    @PutMapping("/api/routines/{area}/{phase}")
    public RoutineView save(CurrentMember me, @PathVariable Area area, @PathVariable Phase phase,
                            @Valid @RequestBody RoutineRequest body) {
        return service.save(me.id(), area, phase, body.drillIds());
    }

    @DeleteMapping("/api/routines/{area}/{phase}")
    public RoutineView reset(CurrentMember me, @PathVariable Area area, @PathVariable Phase phase) {
        return service.reset(me.id(), area, phase);
    }
}
