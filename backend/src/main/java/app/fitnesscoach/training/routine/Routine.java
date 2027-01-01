package app.fitnesscoach.training.routine;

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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** A routine the person changed. Without one, the suggested routine applies. */
@Entity
@Table(name = "routines")
public class Routine {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Area area;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Phase phase;

    @ElementCollection
    @CollectionTable(name = "routine_drills", joinColumns = @JoinColumn(name = "routine_id"))
    @OrderColumn(name = "position")
    @Column(name = "drill_id", nullable = false)
    private List<String> drillIds = new ArrayList<>();

    protected Routine() {
    }

    public Routine(UUID memberId, Area area, Phase phase) {
        this.memberId = memberId;
        this.area = area;
        this.phase = phase;
    }

    public List<String> getDrillIds() {
        return drillIds;
    }

    public void setDrillIds(List<String> ids) {
        drillIds.clear();
        drillIds.addAll(ids);
    }
}
