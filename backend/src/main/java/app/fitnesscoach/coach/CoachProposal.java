package app.fitnesscoach.coach;

import app.fitnesscoach.member.Goal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A change suggested by the weekly check-in. Nothing applies until its owner accepts it. */
@Entity
@Table(name = "coach_proposals")
public class CoachProposal {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(name = "week_start", nullable = false)
    private LocalDate weekStart;

    /** Rule and week (or 4-week block), so a turned-down proposal is not repeated for that period. */
    @Column(name = "rule_key", nullable = false)
    private String ruleKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProposalKind kind;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String rationale;

    @Column(name = "kcal_delta")
    private Integer kcalDelta;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_goal")
    private Goal newGoal;

    @Column(name = "new_pace_pct")
    private BigDecimal newPacePct;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProposalStatus status = ProposalStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "decided_at")
    private Instant decidedAt;

    protected CoachProposal() {
    }

    public CoachProposal(UUID memberId, LocalDate weekStart, WeeklyReview.Candidate c) {
        this.memberId = memberId;
        this.weekStart = weekStart;
        this.ruleKey = c.ruleKey();
        this.kind = c.kind();
        this.title = c.title();
        this.rationale = c.rationale();
        this.kcalDelta = c.kcalDelta();
        this.newGoal = c.newGoal();
        this.newPacePct = c.newPacePct();
    }

    /** Brings back an expired proposal that applies again, under the current week. */
    public void reopen(LocalDate weekStart, WeeklyReview.Candidate c) {
        this.weekStart = weekStart;
        this.title = c.title();
        this.rationale = c.rationale();
        this.kcalDelta = c.kcalDelta();
        this.status = ProposalStatus.PENDING;
        this.decidedAt = null;
    }

    public void decide(ProposalStatus status) {
        this.status = status;
        this.decidedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public LocalDate getWeekStart() {
        return weekStart;
    }

    public String getRuleKey() {
        return ruleKey;
    }

    public ProposalKind getKind() {
        return kind;
    }

    public String getTitle() {
        return title;
    }

    public String getRationale() {
        return rationale;
    }

    public Integer getKcalDelta() {
        return kcalDelta;
    }

    public Goal getNewGoal() {
        return newGoal;
    }

    public BigDecimal getNewPacePct() {
        return newPacePct;
    }

    public ProposalStatus getStatus() {
        return status;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }
}
