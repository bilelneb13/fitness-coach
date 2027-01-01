package app.fitnesscoach.training.machine;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** One person's seat and pin settings on a machine, such as "Seat 4, knee pad 2". */
@Entity
@Table(name = "machine_seats")
public class MachineSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "machine_id", nullable = false)
    private UUID machineId;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(nullable = false)
    private String note;

    protected MachineSeat() {
    }

    public MachineSeat(UUID machineId, UUID memberId, String note) {
        this.machineId = machineId;
        this.memberId = memberId;
        this.note = note;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
