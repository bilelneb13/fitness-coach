package app.fitnesscoach.training.session;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One logged set. It records the exercise actually done, so history survives swaps. */
@Entity
@Table(name = "set_logs")
public class SetLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "slot_id")
    private UUID slotId;

    @Column(name = "exercise_id", nullable = false)
    private String exerciseId;

    @Column(name = "set_number", nullable = false)
    private int setNumber;

    @Column(name = "weight_kg", nullable = false)
    private BigDecimal weightKg;

    @Column(nullable = false)
    private int reps;

    /** Reps in reserve, the optional effort rating: 0 means nothing left. */
    private Integer rir;

    /** Seconds rested before this set, or null when unknown. */
    @Column(name = "rest_seconds")
    private Integer restSeconds;

    /** True when the rest was worked out from the time between two logged sets, not measured. */
    @Column(name = "rest_estimated", nullable = false)
    private boolean restEstimated;

    @Column(name = "logged_at", nullable = false)
    private Instant loggedAt = Instant.now();

    protected SetLog() {
    }

    public SetLog(UUID sessionId, UUID slotId, String exerciseId, int setNumber, BigDecimal weightKg, int reps,
                  Integer rir, Integer restSeconds, boolean restEstimated) {
        this.sessionId = sessionId;
        this.slotId = slotId;
        this.exerciseId = exerciseId;
        this.setNumber = setNumber;
        this.weightKg = weightKg;
        this.reps = reps;
        this.rir = rir;
        this.restSeconds = restSeconds;
        this.restEstimated = restEstimated;
    }

    public void update(BigDecimal weightKg, int reps, Integer rir) {
        this.weightKg = weightKg;
        this.reps = reps;
        this.rir = rir;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public UUID getSlotId() {
        return slotId;
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public int getSetNumber() {
        return setNumber;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public int getReps() {
        return reps;
    }

    public Integer getRir() {
        return rir;
    }

    public Integer getRestSeconds() {
        return restSeconds;
    }

    public boolean isRestEstimated() {
        return restEstimated;
    }

    public Instant getLoggedAt() {
        return loggedAt;
    }
}
