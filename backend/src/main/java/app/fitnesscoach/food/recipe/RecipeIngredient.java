package app.fitnesscoach.food.recipe;

import app.fitnesscoach.food.catalog.Unit;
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
import java.util.UUID;

/** One line of a recipe. A line without a food still shows (and goes on the shopping list) but counts zero. */
@Entity
@Table(name = "recipe_ingredients")
public class RecipeIngredient {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipe_id", nullable = false)
    private Recipe recipe;

    @Column(nullable = false)
    private int position;

    @Column(name = "food_id")
    private String foodId;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Unit unit;

    /** The line as typed, or the food name. */
    @Column(nullable = false)
    private String label;

    protected RecipeIngredient() {
    }

    public RecipeIngredient(String foodId, BigDecimal quantity, Unit unit, String label) {
        this.foodId = foodId;
        this.quantity = quantity;
        this.unit = unit;
        this.label = label;
    }

    void attach(Recipe recipe, int position) {
        this.recipe = recipe;
        this.position = position;
    }

    public UUID getId() {
        return id;
    }

    public String getFoodId() {
        return foodId;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public Unit getUnit() {
        return unit;
    }

    public String getLabel() {
        return label;
    }
}
