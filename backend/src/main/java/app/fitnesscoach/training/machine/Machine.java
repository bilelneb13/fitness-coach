package app.fitnesscoach.training.machine;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * One piece of equipment for one exercise, named by brand and loading. The same number on two machines is not the
 * same load, so history is kept per machine (see docs/adr/0003).
 */
@Entity
@Table(name = "machines")
public class Machine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(name = "exercise_id", nullable = false)
    private String exerciseId;

    @Column(nullable = false)
    private String brand;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Loading loading;

    /** The smallest usual jump on this machine, or null for the exercise's default. */
    @Column(name = "step_kg")
    private BigDecimal stepKg;

    @ElementCollection
    @CollectionTable(name = "machine_addons", joinColumns = @JoinColumn(name = "machine_id"))
    @OrderColumn(name = "position")
    @Column(name = "weight_kg", nullable = false)
    private List<BigDecimal> addonsKg = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected Machine() {
    }

    public Machine(UUID householdId, String exerciseId) {
        this.householdId = householdId;
        this.exerciseId = exerciseId;
    }

    public void describe(String brand, Loading loading, BigDecimal stepKg, List<BigDecimal> addonsKg) {
        this.brand = brand;
        this.loading = loading;
        this.stepKg = stepKg;
        this.addonsKg.clear();
        this.addonsKg.addAll(addonsKg);
    }

    public UUID getId() {
        return id;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public String getBrand() {
        return brand;
    }

    public Loading getLoading() {
        return loading;
    }

    public BigDecimal getStepKg() {
        return stepKg;
    }

    public void setStepKg(BigDecimal stepKg) {
        this.stepKg = stepKg;
    }

    public List<BigDecimal> getAddonsKg() {
        return addonsKg;
    }
}
