package app.fitnesscoach.food.shopping;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;

/** A ticked line on a week's generated shopping list. */
@Entity
@Table(name = "shopping_checks")
public class ShoppingCheck {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(name = "week_start", nullable = false)
    private LocalDate weekStart;

    @Column(name = "item_key", nullable = false)
    private String itemKey;

    protected ShoppingCheck() {
    }

    public ShoppingCheck(UUID householdId, LocalDate weekStart, String itemKey) {
        this.householdId = householdId;
        this.weekStart = weekStart;
        this.itemKey = itemKey;
    }

    public String getItemKey() {
        return itemKey;
    }
}
