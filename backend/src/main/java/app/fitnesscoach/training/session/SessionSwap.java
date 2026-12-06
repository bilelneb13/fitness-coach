package app.fitnesscoach.training.session;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** "Machine busy": for this session only, a slot is done with another exercise. */
@Entity
@Table(name = "session_swaps")
public class SessionSwap {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "slot_id", nullable = false)
    private UUID slotId;

    @Column(name = "exercise_id", nullable = false)
    private String exerciseId;

    protected SessionSwap() {
    }

    public SessionSwap(UUID sessionId, UUID slotId, String exerciseId) {
        this.sessionId = sessionId;
        this.slotId = slotId;
        this.exerciseId = exerciseId;
    }

    public UUID getSlotId() {
        return slotId;
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public void setExerciseId(String exerciseId) {
        this.exerciseId = exerciseId;
    }
}
