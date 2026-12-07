package app.fitnesscoach.push;

import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Sends Web Push messages straight to the browser vendors' push services. No third-party service in between. */
@Component
public class HttpPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(HttpPushSender.class);
    /** How long the push service keeps a message for an offline phone. */
    static final int TTL_SECONDS = 12 * 3600;

    private final VapidKeys keys;
    private final PushProperties props;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .proxy(ProxySelector.getDefault()).build();

    public HttpPushSender(VapidKeys keys, PushProperties props) {
        this.keys = keys;
        this.props = props;
    }

    @Override
    public Result send(PushSubscription s, String json) {
        try {
            URI uri = URI.create(s.getEndpoint());
            if (!"https".equals(uri.getScheme())) {
                return Result.GONE;
            }
            byte[] body = WebPushCrypto.encrypt(json.getBytes(StandardCharsets.UTF_8), s.getP256dh(), s.getAuth());
            HttpRequest req = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(15))
                    .header("TTL", String.valueOf(TTL_SECONDS))
                    .header("Urgency", "normal")
                    .header("Content-Encoding", "aes128gcm")
                    .header("Content-Type", "application/octet-stream")
                    .header("Authorization", Vapid.authorization(s.getEndpoint(), props.subject(), keys.publicKey(),
                            keys.privateKey(), Instant.now()))
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();
            int status = http.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status == 404 || status == 410) {
                return Result.GONE;
            }
            if (status >= 200 && status < 300) {
                return Result.DELIVERED;
            }
            log.warn("Push service answered {} for a subscription of member {}", status, s.getMemberId());
            return Result.FAILED;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.FAILED;
        } catch (Exception e) {
            log.warn("Push failed for a subscription of member {}: {}", s.getMemberId(), e.getMessage());
            return Result.FAILED;
        }
    }
}
