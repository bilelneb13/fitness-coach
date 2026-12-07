package app.fitnesscoach.push;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** A notification the coach decided to send, whether or not a device received it. */
@Entity
@Table(name = "notification_log")
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationKind kind;

    @Column(name = "dedupe_key", nullable = false)
    private String dedupeKey;

    @Column(name = "local_date", nullable = false)
    private LocalDate localDate;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String body;

    @Column(nullable = false)
    private int delivered;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt = Instant.now();

    protected NotificationLog() {
    }

    public NotificationLog(UUID memberId, NotificationKind kind, String dedupeKey, LocalDate localDate, String title,
                           String body, int delivered) {
        this.memberId = memberId;
        this.kind = kind;
        this.dedupeKey = dedupeKey;
        this.localDate = localDate;
        this.title = title;
        this.body = body;
        this.delivered = delivered;
    }

    public NotificationKind getKind() {
        return kind;
    }

    public String getDedupeKey() {
        return dedupeKey;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public int getDelivered() {
        return delivered;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
