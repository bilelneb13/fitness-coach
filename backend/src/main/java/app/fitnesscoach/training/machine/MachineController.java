package app.fitnesscoach.training.machine;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.training.machine.MachineService.MachineChoice;
import app.fitnesscoach.training.machine.MachineService.MachineRequest;
import app.fitnesscoach.training.machine.MachineService.MachineView;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MachineController {

    private final MachineService service;

    public MachineController(MachineService service) {
        this.service = service;
    }

    @GetMapping("/api/exercises/{exerciseId}/machines")
    public List<MachineChoice> list(CurrentMember me, @PathVariable String exerciseId) {
        return service.forExercise(me.id(), exerciseId);
    }

    @PostMapping("/api/exercises/{exerciseId}/machines")
    @ResponseStatus(HttpStatus.CREATED)
    public MachineView create(CurrentMember me, @PathVariable String exerciseId,
                              @Valid @RequestBody MachineRequest body) {
        return service.create(me.id(), exerciseId, body);
    }

    @PutMapping("/api/machines/{id}")
    public MachineView update(CurrentMember me, @PathVariable UUID id, @Valid @RequestBody MachineRequest body) {
        return service.update(me.id(), id, body);
    }
}
