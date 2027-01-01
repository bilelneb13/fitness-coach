package app.fitnesscoach.training.session;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** The machine chosen for an exercise in one session; a null machine means "not noted". */
@Entity
@Table(name = "session_machines")
public class SessionMachine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "exercise_id", nullable = false)
    private String exerciseId;

    @Column(name = "machine_id")
    private UUID machineId;

    protected SessionMachine() {
    }

    public SessionMachine(UUID sessionId, String exerciseId, UUID machineId) {
        this.sessionId = sessionId;
        this.exerciseId = exerciseId;
        this.machineId = machineId;
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public UUID getMachineId() {
        return machineId;
    }

    public void setMachineId(UUID machineId) {
        this.machineId = machineId;
    }
}
