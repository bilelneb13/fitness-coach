package app.fitnesscoach.food.recipe;

import app.fitnesscoach.food.nutrition.MealType;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** A household recipe: the whole pot as written. Macros are computed from the ingredients, never stored. */
@Entity
@Table(name = "recipes")
public class Recipe {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(nullable = false)
    private String name;

    /** Comma-separated {@link MealType} names. */
    @Column(name = "meal_types", nullable = false)
    private String mealTypes = "";

    @Column(name = "batch_friendly", nullable = false)
    private boolean batchFriendly;

    @Column
    private String steps;

    @Column
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecipeSource source = RecipeSource.OWN;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<RecipeIngredient> ingredients = new ArrayList<>();

    protected Recipe() {
    }

    public Recipe(UUID householdId, UUID createdBy, RecipeSource source) {
        this.householdId = householdId;
        this.createdBy = createdBy;
        this.source = source;
    }

    public void update(String name, Set<MealType> mealTypes, boolean batchFriendly, String steps, String notes) {
        this.name = name;
        this.mealTypes = mealTypes.stream().sorted().map(Enum::name).collect(Collectors.joining(","));
        this.batchFriendly = batchFriendly;
        this.steps = steps;
        this.notes = notes;
        this.updatedAt = Instant.now();
    }

    public void replaceIngredients(List<RecipeIngredient> next) {
        ingredients.clear();
        int pos = 0;
        for (RecipeIngredient i : next) {
            i.attach(this, pos++);
            ingredients.add(i);
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public String getName() {
        return name;
    }

    public Set<MealType> getMealTypes() {
        if (mealTypes.isBlank()) {
            return EnumSet.noneOf(MealType.class);
        }
        return Arrays.stream(mealTypes.split(",")).map(MealType::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(MealType.class)));
    }

    public boolean isBatchFriendly() {
        return batchFriendly;
    }

    public String getSteps() {
        return steps;
    }

    public String getNotes() {
        return notes;
    }

    public RecipeSource getSource() {
        return source;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<RecipeIngredient> getIngredients() {
        return ingredients;
    }
}
