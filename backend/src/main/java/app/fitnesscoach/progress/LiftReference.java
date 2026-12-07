package app.fitnesscoach.progress;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** "My best before the break" for one lift, as an estimated one-rep max. Typed by the owner, private to them. */
@Entity
@Table(name = "lift_references")
public class LiftReference {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(name = "exercise_id", nullable = false)
    private String exerciseId;

    @Column(name = "e1rm_kg", nullable = false)
    private BigDecimal e1rmKg;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected LiftReference() {
    }

    public LiftReference(UUID memberId, String exerciseId, BigDecimal e1rmKg) {
        this.memberId = memberId;
        this.exerciseId = exerciseId;
        this.e1rmKg = e1rmKg;
    }

    public void setE1rmKg(BigDecimal e1rmKg) {
        this.e1rmKg = e1rmKg;
        this.updatedAt = Instant.now();
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public BigDecimal getE1rmKg() {
        return e1rmKg;
    }
}
