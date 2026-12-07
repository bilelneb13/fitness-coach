package app.fitnesscoach.push;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Push settings under {@code coach.push.*}. VAPID keys are optional: without them the server generates a pair on
 * first start and keeps it in the database. The subject is a contact the push services can reach.
 */
@ConfigurationProperties(prefix = "coach.push")
public record PushProperties(String vapidPublicKey, String vapidPrivateKey, String subject,
                             Boolean schedulerEnabled) {

    public PushProperties {
        if (subject == null || subject.isBlank()) {
            subject = "mailto:coach@example.com";
        }
        if (schedulerEnabled == null) {
            schedulerEnabled = true;
        }
    }
}
