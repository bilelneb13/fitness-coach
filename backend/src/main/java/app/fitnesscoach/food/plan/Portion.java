package app.fitnesscoach.food.plan;

import app.fitnesscoach.food.nutrition.Macros;
import app.fitnesscoach.food.nutrition.MealType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** One person's share of a pot for one meal. Counts as eaten unless they declare a change. */
@Entity
@Table(name = "portions")
public class Portion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cook_id", nullable = false)
    private Cook cook;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(name = "eat_date", nullable = false)
    private LocalDate eatDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealType meal;

    /** Fraction of the pot, 0-1. */
    @Column(nullable = false)
    private BigDecimal share;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PortionStatus status = PortionStatus.PLANNED;

    @Column(name = "replacement_label")
    private String replacementLabel;

    @Column(name = "replacement_kcal")
    private BigDecimal replacementKcal;

    @Column(name = "replacement_protein")
    private BigDecimal replacementProtein;

    @Column(name = "replacement_carbs")
    private BigDecimal replacementCarbs;

    @Column(name = "replacement_fat")
    private BigDecimal replacementFat;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected Portion() {
    }

    public Portion(UUID memberId, LocalDate eatDate, MealType meal, BigDecimal share) {
        this.memberId = memberId;
        this.eatDate = eatDate;
        this.meal = meal;
        this.share = share;
    }

    void attach(Cook cook) {
        this.cook = cook;
    }

    public void declare(PortionStatus status, String label, Macros replacement, UUID by) {
        this.status = status;
        if (status.replaced()) {
            this.replacementLabel = label;
            this.replacementKcal = replacement.kcal();
            this.replacementProtein = replacement.protein();
            this.replacementCarbs = replacement.carbs();
            this.replacementFat = replacement.fat();
        } else {
            this.replacementLabel = null;
            this.replacementKcal = null;
            this.replacementProtein = null;
            this.replacementCarbs = null;
            this.replacementFat = null;
        }
        this.updatedBy = by;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Cook getCook() {
        return cook;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public LocalDate getEatDate() {
        return eatDate;
    }

    public MealType getMeal() {
        return meal;
    }

    public BigDecimal getShare() {
        return share;
    }

    public PortionStatus getStatus() {
        return status;
    }

    public String getReplacementLabel() {
        return replacementLabel;
    }

    public Macros getReplacement() {
        if (replacementKcal == null) {
            return Macros.ZERO;
        }
        return new Macros(replacementKcal, replacementProtein, replacementCarbs, replacementFat);
    }
}
