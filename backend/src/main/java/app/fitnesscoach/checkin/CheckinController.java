package app.fitnesscoach.checkin;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.checkin.CheckinService.CheckinUpdate;
import app.fitnesscoach.checkin.CheckinService.CheckinView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Your own daily check-in. There is no endpoint to read someone else's. */
@RestController
@RequestMapping("/api/checkins")
public class CheckinController {

    private final CheckinService service;

    public CheckinController(CheckinService service) {
        this.service = service;
    }

    public record CheckinRequest(
            @DecimalMin("0") @DecimalMax("16") BigDecimal sleepHours,
            @Min(1) @Max(5) Integer sleepQuality,
            @Min(0) @Max(100_000) Integer steps,
            Boolean creatine,
            LocalTime caffeineAt) {
    }

    @GetMapping("/{date}")
    public CheckinView get(CurrentMember me, @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.get(me.id(), date);
    }

    @PutMapping("/{date}")
    public CheckinView put(CurrentMember me, @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                           @Valid @RequestBody CheckinRequest body) {
        return service.upsert(me.id(), date, new CheckinUpdate(body.sleepHours(), body.sleepQuality(), body.steps(),
                Boolean.TRUE.equals(body.creatine()), body.caffeineAt()));
    }
}
