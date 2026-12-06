package app.fitnesscoach.training.session;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Two household members training at the same time: shared warm-up and finisher, separate lifts. */
@Entity
@Table(name = "together_sessions")
public class TogetherSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "household_id", nullable = false)
    private UUID householdId;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(name = "session_date", nullable = false)
    private LocalDate date;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected TogetherSession() {
    }

    public TogetherSession(UUID householdId, UUID createdBy, LocalDate date) {
        this.householdId = householdId;
        this.createdBy = createdBy;
        this.date = date;
    }

    public UUID getId() {
        return id;
    }

    public UUID getHouseholdId() {
        return householdId;
    }

    public UUID getCreatedBy() {
        return createdBy;
    }

    public LocalDate getDate() {
        return date;
    }
}
