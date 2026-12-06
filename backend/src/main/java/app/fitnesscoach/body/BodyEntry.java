package app.fitnesscoach.body;

import app.fitnesscoach.member.Member;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * One day of body data for one person. Weight is a best-effort daily weigh-in;
 * waist and hips are usually logged weekly. Any field can be empty.
 */
@Entity
@Table(name = "body_entries")
public class BodyEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Column(name = "entry_date", nullable = false)
    private LocalDate date;

    @Column(name = "weight_kg")
    private BigDecimal weightKg;

    @Column(name = "waist_cm")
    private BigDecimal waistCm;

    @Column(name = "hips_cm")
    private BigDecimal hipsCm;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected BodyEntry() {
    }

    public BodyEntry(Member member, LocalDate date) {
        this.member = member;
        this.date = date;
    }

    public void update(BigDecimal weightKg, BigDecimal waistCm, BigDecimal hipsCm) {
        this.weightKg = weightKg;
        this.waistCm = waistCm;
        this.hipsCm = hipsCm;
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Member getMember() {
        return member;
    }

    public LocalDate getDate() {
        return date;
    }

    public BigDecimal getWeightKg() {
        return weightKg;
    }

    public BigDecimal getWaistCm() {
        return waistCm;
    }

    public BigDecimal getHipsCm() {
        return hipsCm;
    }
}
