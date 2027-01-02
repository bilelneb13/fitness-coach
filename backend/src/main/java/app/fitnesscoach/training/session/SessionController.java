package app.fitnesscoach.training.session;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.training.session.SessionViews.AreaRequest;
import app.fitnesscoach.training.session.SessionViews.BlocksRequest;
import app.fitnesscoach.training.session.SessionViews.DrillsRequest;
import app.fitnesscoach.training.session.SessionViews.MachineChoiceRequest;
import app.fitnesscoach.training.session.SessionViews.SessionSummary;
import app.fitnesscoach.training.session.SessionViews.SessionView;
import app.fitnesscoach.training.session.SessionViews.SetRequest;
import app.fitnesscoach.training.session.SessionViews.LastMealRequest;
import app.fitnesscoach.training.session.SessionViews.SlotSettingsRequest;
import app.fitnesscoach.training.session.SessionViews.StartRequest;
import app.fitnesscoach.training.session.SessionViews.SwapRequest;
import jakarta.validation.Valid;
import java.time.LocalDate;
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

/** Your own training sessions. Every write returns the whole session, so the screen has one source of truth. */
@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final SessionService service;

    public SessionController(SessionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SessionView start(CurrentMember me, @RequestBody StartRequest body) {
        return service.start(me.id(), body);
    }

    @GetMapping
    public List<SessionSummary> list(CurrentMember me,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.list(me.id(), from, to);
    }

    @GetMapping("/{id}")
    public SessionView get(CurrentMember me, @PathVariable UUID id) {
        return service.get(me.id(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void discard(CurrentMember me, @PathVariable UUID id) {
        service.discard(me.id(), id);
    }

    @PostMapping("/{id}/finish")
    public SessionView finish(CurrentMember me, @PathVariable UUID id) {
        return service.finish(me.id(), id);
    }

    @PutMapping("/{id}/last-meal")
    public SessionView lastMeal(CurrentMember me, @PathVariable UUID id, @Valid @RequestBody LastMealRequest body) {
        return service.setLastMeal(me.id(), id, body.lastMeal());
    }

    @PostMapping("/{id}/together")
    public SessionView together(CurrentMember me, @PathVariable UUID id) {
        return service.trainTogether(me.id(), id);
    }

    @PutMapping("/{id}/blocks")
    public SessionView blocks(CurrentMember me, @PathVariable UUID id, @RequestBody BlocksRequest body) {
        return service.updateBlocks(me.id(), id, body);
    }

    @PutMapping("/{id}/drills")
    public SessionView drills(CurrentMember me, @PathVariable UUID id, @Valid @RequestBody DrillsRequest body) {
        return service.updateDrills(me.id(), id, body);
    }

    @PutMapping("/{id}/area")
    public SessionView area(CurrentMember me, @PathVariable UUID id, @RequestBody AreaRequest body) {
        return service.setRoutineArea(me.id(), id, body.area());
    }

    @PostMapping("/{id}/sets")
    public SessionView logSet(CurrentMember me, @PathVariable UUID id, @Valid @RequestBody SetRequest body) {
        return service.logSet(me.id(), id, body);
    }

    @PutMapping("/{id}/sets/{setId}")
    public SessionView updateSet(CurrentMember me, @PathVariable UUID id, @PathVariable UUID setId,
                                 @Valid @RequestBody SetDetails body) {
        return service.updateSet(me.id(), id, setId, body);
    }

    @DeleteMapping("/{id}/sets/{setId}")
    public SessionView deleteSet(CurrentMember me, @PathVariable UUID id, @PathVariable UUID setId) {
        return service.deleteSet(me.id(), id, setId);
    }

    @DeleteMapping("/{id}/exercises/{exerciseId}")
    public SessionView removeExercise(CurrentMember me, @PathVariable UUID id, @PathVariable String exerciseId) {
        return service.removeExercise(me.id(), id, exerciseId);
    }

    @PutMapping("/{id}/slots/{slotId}/settings")
    public SessionView slotSettings(CurrentMember me, @PathVariable UUID id, @PathVariable UUID slotId,
                                    @Valid @RequestBody SlotSettingsRequest body) {
        return service.updateSlotSettings(me.id(), id, slotId, body);
    }

    @PutMapping("/{id}/exercises/{exerciseId}/machine")
    public SessionView machine(CurrentMember me, @PathVariable UUID id, @PathVariable String exerciseId,
                               @RequestBody MachineChoiceRequest body) {
        return service.chooseMachine(me.id(), id, exerciseId, body.machineId());
    }

    @PostMapping("/{id}/swaps")
    public SessionView swap(CurrentMember me, @PathVariable UUID id, @Valid @RequestBody SwapRequest body) {
        return service.swap(me.id(), id, body);
    }
}
