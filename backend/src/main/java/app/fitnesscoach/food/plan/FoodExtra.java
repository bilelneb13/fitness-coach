package app.fitnesscoach.food.plan;

import app.fitnesscoach.food.nutrition.Macros;
import app.fitnesscoach.food.nutrition.MealType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** An extra item one person ate on a day, on top of the plan. Private to that person. */
@Entity
@Table(name = "food_extras")
public class FoodExtra {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(name = "eat_date", nullable = false)
    private LocalDate eatDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MealType meal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ExtraKind kind;

    @Column(nullable = false)
    private String label;

    @Column(nullable = false)
    private BigDecimal kcal;

    @Column(nullable = false)
    private BigDecimal protein;

    @Column(nullable = false)
    private BigDecimal carbs;

    @Column(nullable = false)
    private BigDecimal fat;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected FoodExtra() {
    }

    public FoodExtra(UUID memberId, LocalDate eatDate, MealType meal, ExtraKind kind, String label, Macros m) {
        this.memberId = memberId;
        this.eatDate = eatDate;
        this.meal = meal;
        this.kind = kind;
        this.label = label;
        Macros r = m.rounded();
        this.kcal = r.kcal();
        this.protein = r.protein();
        this.carbs = r.carbs();
        this.fat = r.fat();
    }

    public UUID getId() {
        return id;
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

    public ExtraKind getKind() {
        return kind;
    }

    public String getLabel() {
        return label;
    }

    public Macros getMacros() {
        return new Macros(kcal, protein, carbs, fat);
    }
}
