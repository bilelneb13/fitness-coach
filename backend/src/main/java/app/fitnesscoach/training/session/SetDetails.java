package app.fitnesscoach.training.session;

import app.fitnesscoach.common.BadRequestException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * What was done in one set. Everything but the weight and the reps is optional.
 *
 * @param weightKg      the whole load, add-on weight included; below zero means help, on bodyweight exercises
 * @param addonKg       the part of the load that came from the machine's add-on weights
 * @param otherSideReps the second side's reps, when the two sides differ
 * @param holdSeconds   set for a timed hold, where reps is 1
 */
public record SetDetails(
        @NotNull @DecimalMin("-200") @DecimalMax("500") BigDecimal weightKg,
        @Min(0) @Max(100) int reps,
        @Min(0) @Max(10) Integer rir,
        @DecimalMin("0") @DecimalMax("50") BigDecimal addonKg,
        SetType type,
        Sides sides,
        @Min(0) @Max(100) Integer otherSideReps,
        @Min(1) @Max(30) Integer pauseSeconds,
        @Min(1) @Max(1800) Integer holdSeconds,
        @Size(max = 8) List<@NotNull @Valid Drop> drops) {

    public SetDetails {
        addonKg = addonKg == null ? BigDecimal.ZERO : addonKg;
        type = type == null ? SetType.NORMAL : type;
        sides = sides == null ? Sides.BOTH : sides;
        drops = drops == null ? List.of() : drops;
    }

    /** Checks what single fields can't say. */
    public void check(boolean bodyweight) {
        if (!bodyweight && (weightKg.signum() < 0 || drops.stream().anyMatch(d -> d.weightKg().signum() < 0))) {
            throw new BadRequestException("The weight can't be below zero");
        }
        if ((type == SetType.DROP) == drops.isEmpty()) {
            throw new BadRequestException("A drop set needs at least one drop, and other sets have none");
        }
        if (sides == Sides.BOTH && otherSideReps != null) {
            throw new BadRequestException("Only one-sided sets have different reps per side");
        }
        if (holdSeconds != null && pauseSeconds != null) {
            throw new BadRequestException("A set is either a timed hold or has a pause in each rep");
        }
    }
}
