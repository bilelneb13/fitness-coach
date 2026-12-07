package app.fitnesscoach.push;

import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Every 5 minutes, checks each person with a subscribed device for due notifications. */
@Component
@EnableScheduling
@ConditionalOnProperty(prefix = "coach.push", name = "scheduler-enabled", havingValue = "true", matchIfMissing = true)
public class NotificationScheduler {

    private static final Logger log = LoggerFactory.getLogger(NotificationScheduler.class);

    private final PushSubscriptionRepository subscriptions;
    private final NotificationService notifications;

    public NotificationScheduler(PushSubscriptionRepository subscriptions, NotificationService notifications) {
        this.subscriptions = subscriptions;
        this.notifications = notifications;
    }

    @Scheduled(fixedDelayString = "PT5M", initialDelayString = "PT1M")
    public void run() {
        Instant now = Instant.now();
        for (UUID memberId : subscriptions.memberIdsWithSubscriptions()) {
            try {
                notifications.runFor(memberId, now);
            } catch (RuntimeException e) {
                log.warn("Notifications for member {} failed: {}", memberId, e.getMessage());
            }
        }
    }
}
