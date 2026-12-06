package app.fitnesscoach.training.proposal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * A suggested program improvement. Nothing changes until the owner accepts it; a rejected one is not
 * proposed again.
 */
@Entity
@Table(name = "program_proposals")
public class Proposal {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "program_id", nullable = false)
    private UUID programId;

    /** Identifies the rule and its target, so the same advice is not repeated after a rejection. */
    @Column(name = "rule_key", nullable = false)
    private String ruleKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false)
    private ChangeType changeType;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String rationale;

    @Column(name = "day_id")
    private UUID dayId;

    @Column(name = "slot_id")
    private UUID slotId;

    @Column(name = "exercise_id")
    private String exerciseId;

    private Integer sets;

    @Column(name = "rep_min")
    private Integer repMin;

    @Column(name = "rep_max")
    private Integer repMax;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProposalStatus status = ProposalStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "decided_at")
    private Instant decidedAt;

    protected Proposal() {
    }

    public Proposal(UUID programId, ProgramAnalyzer.Candidate c) {
        this.programId = programId;
        this.ruleKey = c.ruleKey();
        this.changeType = c.changeType();
        this.title = c.title();
        this.rationale = c.rationale();
        this.dayId = c.dayId();
        this.slotId = c.slotId();
        this.exerciseId = c.exerciseId();
        this.sets = c.sets();
        this.repMin = c.repMin();
        this.repMax = c.repMax();
    }

    public void decide(ProposalStatus status) {
        this.status = status;
        this.decidedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getProgramId() {
        return programId;
    }

    public String getRuleKey() {
        return ruleKey;
    }

    public ChangeType getChangeType() {
        return changeType;
    }

    public String getTitle() {
        return title;
    }

    public String getRationale() {
        return rationale;
    }

    public UUID getDayId() {
        return dayId;
    }

    public UUID getSlotId() {
        return slotId;
    }

    public String getExerciseId() {
        return exerciseId;
    }

    public Integer getSets() {
        return sets;
    }

    public Integer getRepMin() {
        return repMin;
    }

    public Integer getRepMax() {
        return repMax;
    }

    public ProposalStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
