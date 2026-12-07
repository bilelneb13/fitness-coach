package app.fitnesscoach.coach;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** The coach's note for one person's week, written once and kept. */
@Entity
@Table(name = "weekly_notes")
public class WeeklyNote {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(name = "week_start", nullable = false)
    private LocalDate weekStart;

    @Column(nullable = false)
    private String message;

    @Column(name = "by_ai", nullable = false)
    private boolean byAi;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected WeeklyNote() {
    }

    public WeeklyNote(UUID memberId, LocalDate weekStart, String message, boolean byAi) {
        this.memberId = memberId;
        this.weekStart = weekStart;
        this.message = message;
        this.byAi = byAi;
    }

    public String getMessage() {
        return message;
    }

    public boolean isByAi() {
        return byAi;
    }
}
