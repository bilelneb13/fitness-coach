package app.fitnesscoach.food.shopping;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A line added by hand to a week's shopping list (washing-up liquid, coffee). */
@Entity
@Table(name = "shopping_extras")
public class ShoppingExtra {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(name = "week_start", nullable = false)
    private LocalDate weekStart;

    @Column(nullable = false)
    private String label;

    @Column(nullable = false)
    private boolean checked;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected ShoppingExtra() {
    }

    public ShoppingExtra(UUID householdId, LocalDate weekStart, String label) {
        this.householdId = householdId;
        this.weekStart = weekStart;
        this.label = label;
    }

    public UUID getId() {
        return id;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public String getLabel() {
        return label;
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
    }
}
