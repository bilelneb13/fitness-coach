package app.fitnesscoach.training.program;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * A place in a training day: which exercise, how many sets, and the rep range for double progression.
 * Its id stays the same when the exercise is swapped, so the slot's history follows it.
 */
@Entity
@Table(name = "program_slots")
public class ProgramSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "day_id", nullable = false)
    private ProgramDay day;

    @Column(nullable = false)
    private int position;

    @Column(name = "exercise_id", nullable = false)
    private String exerciseId;

    @Column(nullable = false)
    private int sets;

    @Column(name = "rep_min", nullable = false)
    private int repMin;

    @Column(name = "rep_max", nullable = false)
    private int repMax;

    @Column(name = "rest_seconds")
    private Integer restSeconds;

    @Column(name = "weight_step_kg")
    private BigDecimal weightStepKg;

    private String notes;

    protected ProgramSlot() {
    }

    ProgramSlot(ProgramDay day, int position, String exerciseId, int sets, int repMin, int repMax,
                Integer restSeconds, BigDecimal weightStepKg, String notes) {
        this.day = day;
        this.position = position;
        update(exerciseId, sets, repMin, repMax, restSeconds, weightStepKg, notes);
    }

    public void update(String exerciseId, int sets, int repMin, int repMax, Integer restSeconds,
                       BigDecimal weightStepKg, String notes) {
        this.exerciseId = exerciseId;
        this.sets = sets;
        this.repMin = repMin;
        this.repMax = repMax;
        this.restSeconds = restSeconds;
        this.weightStepKg = weightStepKg;
        this.notes = notes;
    }

    public UUID getId() {
        return id;
    }

    public ProgramDay getDay() {
        return day;
    }

    public int getPosition() {
        return position;
    }

    void setPosition(int position) {
        this.position = position;
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public void setExerciseId(String exerciseId) {
        this.exerciseId = exerciseId;
    }

    public int getSets() {
        return sets;
    }

    public void setSets(int sets) {
        this.sets = sets;
    }

    public int getRepMin() {
        return repMin;
    }

    public int getRepMax() {
        return repMax;
    }

    public void setRepRange(int repMin, int repMax) {
        this.repMin = repMin;
        this.repMax = repMax;
    }

    public Integer getRestSeconds() {
        return restSeconds;
    }

    public BigDecimal getWeightStepKg() {
        return weightStepKg;
    }

    public void setRestSeconds(Integer restSeconds) {
        this.restSeconds = restSeconds;
    }

    public void setWeightStepKg(BigDecimal weightStepKg) {
        this.weightStepKg = weightStepKg;
    }

    public String getNotes() {
        return notes;
    }
}
