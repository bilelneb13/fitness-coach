package app.fitnesscoach.body;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.body.BodyDataService.EntriesView;
import app.fitnesscoach.body.BodyDataService.VisibleEntry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class BodyEntryController {

    private final BodyDataService service;

    public BodyEntryController(BodyDataService service) {
        this.service = service;
    }

    public record EntryRequest(
            @DecimalMin("25") @DecimalMax("400") BigDecimal weightKg,
            @DecimalMin("30") @DecimalMax("250") BigDecimal waistCm,
            @DecimalMin("30") @DecimalMax("250") BigDecimal hipsCm) {
    }

    /** Log or correct your own entry for a day. */
    @PutMapping("/body-entries/{date}")
    public VisibleEntry upsert(CurrentMember me,
                               @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                               @Valid @RequestBody EntryRequest body) {
        return service.upsertOwn(me.id(), date, body.weightKg(), body.waistCm(), body.hipsCm());
    }

    @DeleteMapping("/body-entries/{date}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(CurrentMember me,
                       @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        service.deleteOwn(me.id(), date);
    }

    /** Someone's entries, as far as you are allowed to see them. Use your own id for your data. */
    @GetMapping("/members/{memberId}/body-entries")
    public EntriesView list(CurrentMember me,
                            @PathVariable UUID memberId,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.list(me.id(), memberId, from, to);
    }
}
