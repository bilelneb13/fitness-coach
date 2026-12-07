package app.fitnesscoach.food.catalog;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** A food a household added (usually from a package label) because the built-in table did not have it. */
@Entity
@Table(name = "custom_foods")
public class CustomFood {

    @Id
    private String id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FoodCategory category;

    @Column(nullable = false)
    private BigDecimal kcal;

    @Column(nullable = false)
    private BigDecimal protein;

    @Column(nullable = false)
    private BigDecimal carbs;

    @Column(nullable = false)
    private BigDecimal fat;

    /** Comma-separated {@link FoodTag} names. */
    @Column(nullable = false)
    private String tags = "";

    @Column(name = "grams_per_piece")
    private BigDecimal gramsPerPiece;

    @Column(name = "piece_name")
    private String pieceName;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected CustomFood() {
    }

    public CustomFood(UUID householdId, String name, FoodCategory category, BigDecimal kcal, BigDecimal protein,
                      BigDecimal carbs, BigDecimal fat, Set<FoodTag> tags, BigDecimal gramsPerPiece, String pieceName) {
        this.id = "custom-" + UUID.randomUUID().toString().substring(0, 8);
        this.householdId = householdId;
        this.name = name;
        this.category = category;
        this.kcal = kcal;
        this.protein = protein;
        this.carbs = carbs;
        this.fat = fat;
        this.tags = tags.stream().map(Enum::name).sorted().collect(Collectors.joining(","));
        this.gramsPerPiece = gramsPerPiece;
        this.pieceName = pieceName;
    }

    public String getId() {
        return id;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public Food toFood() {
        Set<FoodTag> tagSet = tags.isBlank() ? EnumSet.noneOf(FoodTag.class) : Arrays.stream(tags.split(","))
                .map(FoodTag::valueOf).collect(Collectors.toCollection(() -> EnumSet.noneOf(FoodTag.class)));
        return new Food(id, name, category, kcal, protein, carbs, fat, tagSet, gramsPerPiece, pieceName, null,
                List.of(), true);
    }
}
