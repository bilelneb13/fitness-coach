package app.fitnesscoach.training.session;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/** One lighter stage of a drop set. The weight includes any add-on weight. */
@Embeddable
public record Drop(
        @NotNull @DecimalMin("-200") @DecimalMax("500") @Column(name = "weight_kg", nullable = false) BigDecimal weightKg,
        @DecimalMin("0") @DecimalMax("50") @Column(name = "addon_kg", nullable = false) BigDecimal addonKg,
        @NotNull @Min(0) @Max(100) @Column(nullable = false) Integer reps) {

    public Drop {
        addonKg = addonKg == null ? BigDecimal.ZERO : addonKg;
    }
}
