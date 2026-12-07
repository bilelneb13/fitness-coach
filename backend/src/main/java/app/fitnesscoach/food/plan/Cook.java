package app.fitnesscoach.food.plan;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** One pot: a recipe cooked on a date at some scale, split into portions for people and meals. Household-shared. */
@Entity
@Table(name = "cooks")
public class Cook {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(name = "recipe_id", nullable = false)
    private UUID recipeId;

    @Column(name = "cook_date", nullable = false)
    private LocalDate cookDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CookMode mode;

    /** How much of the recipe as written goes in the pot (1 = as written). */
    @Column(nullable = false)
    private BigDecimal scale;

    /** Optional count for the whole pot (10 ladles, 8 pieces), so portions can be shown in those units. */
    @Column(name = "total_units")
    private BigDecimal totalUnits;

    @Column(name = "unit_name")
    private String unitName;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "cook", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("eatDate, meal")
    private List<Portion> portions = new ArrayList<>();

    protected Cook() {
    }

    public Cook(UUID householdId, UUID recipeId, LocalDate cookDate, CookMode mode, BigDecimal scale, UUID createdBy) {
        this.householdId = householdId;
        this.recipeId = recipeId;
        this.cookDate = cookDate;
        this.mode = mode;
        this.scale = scale;
        this.createdBy = createdBy;
    }

    public void addPortion(Portion p) {
        p.attach(this);
        portions.add(p);
    }

    /**
     * The week a pot belongs to, for the plan and the shopping list: the week of its first portion. A batch
     * cooked on Sunday for Monday-to-Thursday lunches belongs to the week it feeds, so it goes on that week's
     * shopping list.
     */
    public LocalDate firstMealDate() {
        return portions.stream().map(Portion::getEatDate).min(LocalDate::compareTo).orElse(cookDate);
    }

    public void setUnits(BigDecimal totalUnits, String unitName) {
        this.totalUnits = totalUnits;
        this.unitName = unitName;
    }

    public UUID getId() {
        return id;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getRecipeId() {
        return recipeId;
    }

    public LocalDate getCookDate() {
        return cookDate;
    }

    public CookMode getMode() {
        return mode;
    }

    public BigDecimal getScale() {
        return scale;
    }

    public BigDecimal getTotalUnits() {
        return totalUnits;
    }

    public String getUnitName() {
        return unitName;
    }

    public List<Portion> getPortions() {
        return portions;
    }
}
