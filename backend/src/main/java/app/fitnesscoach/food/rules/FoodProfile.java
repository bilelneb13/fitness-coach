package app.fitnesscoach.food.rules;

import app.fitnesscoach.food.nutrition.ActivityLevel;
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

/**
 * A person's food settings: hard rules, soft dislikes, activity level, the pace of their goal, and their
 * daily targets. Targets are stored, never recalculated silently: the person accepts a calculated value or
 * types their own.
 */
@Entity
@Table(name = "food_profiles")
public class FoodProfile {

    @Id
    @Column(name = "member_id")
    private UUID memberId;

    /** Comma-separated {@link FoodRule} names. */
    @Column(nullable = false)
    private String rules = "";

    /** Comma-separated free text, lower case. */
    @Column(nullable = false)
    private String dislikes = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_level", nullable = false)
    private ActivityLevel activityLevel = ActivityLevel.MODERATE;

    /** Pace of the goal: for fat loss, % of body weight lost per week; for muscle gain, % calorie surplus. */
    @Column(name = "goal_pace_pct")
    private BigDecimal goalPacePct;

    @Column(name = "kcal_target")
    private Integer kcalTarget;

    @Column(name = "protein_target")
    private Integer proteinTarget;

    @Column(name = "carbs_target")
    private Integer carbsTarget;

    @Column(name = "fat_target")
    private Integer fatTarget;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected FoodProfile() {
    }

    public FoodProfile(UUID memberId) {
        this.memberId = memberId;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public Set<FoodRule> getRules() {
        if (rules.isBlank()) {
            return EnumSet.noneOf(FoodRule.class);
        }
        return Arrays.stream(rules.split(",")).map(FoodRule::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(FoodRule.class)));
    }

    public List<String> getDislikes() {
        return dislikes.isBlank() ? List.of() : Arrays.stream(dislikes.split(",")).map(String::trim)
                .filter(s -> !s.isEmpty()).toList();
    }

    public ActivityLevel getActivityLevel() {
        return activityLevel;
    }

    public BigDecimal getGoalPacePct() {
        return goalPacePct;
    }

    public boolean hasTargets() {
        return kcalTarget != null;
    }

    public Integer getKcalTarget() {
        return kcalTarget;
    }

    public Integer getProteinTarget() {
        return proteinTarget;
    }

    public Integer getCarbsTarget() {
        return carbsTarget;
    }

    public Integer getFatTarget() {
        return fatTarget;
    }

    public void updateSettings(Set<FoodRule> rules, List<String> dislikes, ActivityLevel activityLevel,
                               BigDecimal goalPacePct) {
        this.rules = rules.stream().map(Enum::name).sorted().collect(Collectors.joining(","));
        this.dislikes = dislikes.stream().map(d -> d.trim().toLowerCase().replace(",", " "))
                .filter(d -> !d.isEmpty()).distinct().limit(30).collect(Collectors.joining(","));
        this.activityLevel = activityLevel;
        this.goalPacePct = goalPacePct;
        this.updatedAt = Instant.now();
    }

    public void setGoalPacePct(BigDecimal goalPacePct) {
        this.goalPacePct = goalPacePct;
        this.updatedAt = Instant.now();
    }

    public void setTargets(Integer kcal, Integer protein, Integer carbs, Integer fat) {
        this.kcalTarget = kcal;
        this.proteinTarget = protein;
        this.carbsTarget = carbs;
        this.fatTarget = fat;
        this.updatedAt = Instant.now();
    }
}
