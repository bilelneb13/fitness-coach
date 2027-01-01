package app.fitnesscoach.training.exercise;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** An exercise a household added because the built-in library did not have it. */
@Entity
@Table(name = "custom_exercises")
public class CustomExercise {

    @Id
    private String id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "primary_muscle", nullable = false)
    private Muscle primaryMuscle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MovementPattern pattern;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Equipment equipment;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected CustomExercise() {
    }

    public CustomExercise(UUID householdId, String name, Muscle primaryMuscle, MovementPattern pattern,
                          Equipment equipment) {
        this.id = "custom-" + UUID.randomUUID().toString().substring(0, 13);
        this.householdId = householdId;
        this.name = name;
        this.primaryMuscle = primaryMuscle;
        this.pattern = pattern;
        this.equipment = equipment;
    }

    public String getId() {
        return id;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public Exercise toExercise() {
        boolean compound = switch (pattern) {
            case HORIZONTAL_PUSH, VERTICAL_PUSH, HORIZONTAL_PULL, VERTICAL_PULL, SQUAT, HINGE, LUNGE, HIP_THRUST,
                 CARRY -> true;
            default -> false;
        };
        return new Exercise(id, name, primaryMuscle, null, List.of(), pattern, equipment, compound, true, false,
                List.of());
    }
}
