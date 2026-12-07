package app.fitnesscoach.push;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A browser or phone that allowed notifications for one person. */
@Entity
@Table(name = "push_subscriptions")
public class PushSubscription {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "member_id", nullable = false)
    private UUID memberId;

    @Column(nullable = false)
    private String endpoint;

    @Column(nullable = false)
    private String p256dh;

    @Column(nullable = false)
    private String auth;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "last_sent_at")
    private Instant lastSentAt;

    protected PushSubscription() {
    }

    public PushSubscription(UUID memberId, String endpoint, String p256dh, String auth, String userAgent) {
        this.memberId = memberId;
        this.endpoint = endpoint;
        update(memberId, p256dh, auth, userAgent);
    }

    public void update(UUID memberId, String p256dh, String auth, String userAgent) {
        this.memberId = memberId;
        this.p256dh = p256dh;
        this.auth = auth;
        this.userAgent = userAgent == null ? null : userAgent.substring(0, Math.min(300, userAgent.length()));
    }

    public void sent() {
        this.lastSentAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getMemberId() {
        return memberId;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public String getP256dh() {
        return p256dh;
    }

    public String getAuth() {
        return auth;
    }
}
