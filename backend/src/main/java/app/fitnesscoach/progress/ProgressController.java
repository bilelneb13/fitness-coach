package app.fitnesscoach.progress;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.progress.ProgressService.ProgressView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Your own progress. There is no way to ask for someone else's: the partner's view comes with the dashboard. */
@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressService service;

    public ProgressController(ProgressService service) {
        this.service = service;
    }

    public record ReferenceRequest(@DecimalMin("1") @DecimalMax("600") BigDecimal e1rmKg) {
    }

    @GetMapping
    public ProgressView progress(CurrentMember me, @RequestParam(defaultValue = "90") int days) {
        return service.view(me.id(), days);
    }

    /** Your best before a break for one lift; null clears it. */
    @PutMapping("/lift-references/{exerciseId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setReference(CurrentMember me, @PathVariable String exerciseId,
                             @Valid @RequestBody ReferenceRequest body) {
        service.setReference(me.id(), exerciseId, body.e1rmKg());
    }
}
