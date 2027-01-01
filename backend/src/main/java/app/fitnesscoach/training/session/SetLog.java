package app.fitnesscoach.training.session;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "set_type", nullable = false)
    private SetType type = SetType.NORMAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Sides sides = Sides.BOTH;

    /** The machine it was done on, or null when not noted. */
    @Column(name = "machine_id")
    private UUID machineId;

    /** The part of the weight that came from the machine's add-on weights. */
    @Column(name = "addon_kg", nullable = false)
    private BigDecimal addonKg = BigDecimal.ZERO;

    /** Reps of the second side, when the two sides differ. */
    @Column(name = "other_side_reps")
    private Integer otherSideReps;

    /** Seconds held inside each rep. */
    @Column(name = "pause_seconds")
    private Integer pauseSeconds;

    /** Set for a timed hold: the set is measured in seconds, not reps. */
    @Column(name = "hold_seconds")
    private Integer holdSeconds;

    @ElementCollection
    @CollectionTable(name = "set_drops", joinColumns = @JoinColumn(name = "set_id"))
    @OrderColumn(name = "position")
    private List<Drop> drops = new ArrayList<>();

    @Column(name = "logged_at", nullable = false)
    private Instant loggedAt = Instant.now();

    protected SetLog() {
    }

    public SetLog(UUID sessionId, UUID slotId, String exerciseId, int setNumber, UUID machineId, SetDetails details,
                  Integer restSeconds, boolean restEstimated) {
        this.sessionId = sessionId;
        this.slotId = slotId;
        this.exerciseId = exerciseId;
        this.setNumber = setNumber;
        this.machineId = machineId;
        update(details);
        this.restSeconds = restSeconds;
        this.restEstimated = restEstimated;
    }

    public void update(SetDetails d) {
        this.weightKg = d.weightKg();
        this.addonKg = d.addonKg();
        this.reps = d.reps();
        this.otherSideReps = d.otherSideReps();
        this.rir = d.rir();
        this.type = d.type();
        this.sides = d.sides();
        this.pauseSeconds = d.pauseSeconds();
        this.holdSeconds = d.holdSeconds();
        this.drops.clear();
        this.drops.addAll(d.drops());
    }

    /** Warm-up sets don't count towards targets, trends or bests. */
    public boolean isWorking() {
        return type != SetType.WARM_UP;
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

    public SetType getType() {
        return type;
    }

    public Sides getSides() {
        return sides;
    }

    public UUID getMachineId() {
        return machineId;
    }

    public BigDecimal getAddonKg() {
        return addonKg;
    }

    public Integer getOtherSideReps() {
        return otherSideReps;
    }

    public Integer getPauseSeconds() {
        return pauseSeconds;
    }

    public Integer getHoldSeconds() {
        return holdSeconds;
    }

    public List<Drop> getDrops() {
        return drops;
    }

    public Instant getLoggedAt() {
        return loggedAt;
    }
}
