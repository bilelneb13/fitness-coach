package app.fitnesscoach.push;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Signature;
import java.security.interfaces.ECPrivateKey;
import java.time.Instant;

/**
 * VAPID (RFC 8292): identifies this server to the browser's push service with a short-lived ES256 token.
 */
public final class Vapid {

    private Vapid() {
    }

    /** The {@code Authorization} header value for one push request. */
    public static String authorization(String endpoint, String subject, byte[] publicKey, ECPrivateKey privateKey,
                                       Instant now) throws GeneralSecurityException {
        URI uri = URI.create(endpoint);
        String audience = uri.getScheme() + "://" + uri.getHost() + (uri.getPort() == -1 ? "" : ":" + uri.getPort());
        String header = EcKeys.b64("{\"typ\":\"JWT\",\"alg\":\"ES256\"}".getBytes(StandardCharsets.UTF_8));
        String claims = EcKeys.b64("{\"aud\":\"%s\",\"exp\":%d,\"sub\":\"%s\"}"
                .formatted(audience, now.plusSeconds(12 * 3600).getEpochSecond(), subject.replace("\"", ""))
                .getBytes(StandardCharsets.UTF_8));
        Signature sig = Signature.getInstance("SHA256withECDSAinP1363Format");
        sig.initSign(privateKey);
        sig.update((header + "." + claims).getBytes(StandardCharsets.US_ASCII));
        String token = header + "." + claims + "." + EcKeys.b64(sig.sign());
        return "vapid t=" + token + ", k=" + EcKeys.b64(publicKey);
    }
}
