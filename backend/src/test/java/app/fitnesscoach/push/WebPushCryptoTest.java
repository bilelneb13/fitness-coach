package app.fitnesscoach.push;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.time.Instant;
import java.util.Base64;
import org.junit.jupiter.api.Test;

/** Checked against the worked example in RFC 8291, section 5 and appendix A. */
class WebPushCryptoTest {

    private static final String PLAINTEXT = "V2hlbiBJIGdyb3cgdXAsIEkgd2FudCB0byBiZSBhIHdhdGVybWVsb24";
    private static final String AS_PUBLIC = "BP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A8";
    private static final String AS_PRIVATE = "yfWPiYE-n46HLnH0KqZOF1fJJU3MYrct3AELtAQ-oRw";
    private static final String UA_PUBLIC = "BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4";
    private static final String AUTH = "BTBZMqHH6r4Tts7J_aSIgg";
    private static final String SALT = "DGv6ra1nlYgDCS1FRnbzlw";
    private static final String BODY = "DGv6ra1nlYgDCS1FRnbzlwAAEABBBP4z9KsN6nGRTbVYI_c7VJSPQTBtkgcy27mlmlMoZIIgDll6e3vCYLocInmYWAmS6TlzAC8wEqKK6PBru3jl7A_yl95bQpu6cVPTpK4Mqgkf1CXztLVBSt2Ks3oZwbuwXPXLWyouBWLVWGNWQexSgSxsj_Qulcy4a-fN";

    @Test
    void matchesTheRfcExample() throws Exception {
        KeyPair as = new KeyPair(EcKeys.publicKey(EcKeys.b64(AS_PUBLIC)), EcKeys.privateKey(EcKeys.b64(AS_PRIVATE)));
        byte[] body = WebPushCrypto.encrypt(EcKeys.b64(PLAINTEXT), EcKeys.publicKey(EcKeys.b64(UA_PUBLIC)),
                EcKeys.b64(AUTH), as, EcKeys.b64(SALT));
        assertThat(EcKeys.b64(body)).isEqualTo(BODY);
    }

    @Test
    void rawKeysRoundTrip() throws Exception {
        KeyPair kp = EcKeys.generate();
        byte[] pub = EcKeys.raw((ECPublicKey) kp.getPublic());
        assertThat(pub).hasSize(65);
        assertThat(EcKeys.raw(EcKeys.publicKey(pub))).isEqualTo(pub);
        byte[] priv = EcKeys.raw((java.security.interfaces.ECPrivateKey) kp.getPrivate());
        assertThat(EcKeys.raw(EcKeys.privateKey(priv))).isEqualTo(priv);
    }

    @Test
    void vapidTokenIsAVerifiableEs256Jwt() throws Exception {
        KeyPair kp = EcKeys.generate();
        String auth = Vapid.authorization("https://fcm.googleapis.com/fcm/send/abc", "mailto:coach@example.com",
                EcKeys.raw((ECPublicKey) kp.getPublic()), (java.security.interfaces.ECPrivateKey) kp.getPrivate(),
                Instant.ofEpochSecond(1_800_000_000L));
        assertThat(auth).startsWith("vapid t=").contains(", k=");
        String token = auth.substring("vapid t=".length(), auth.indexOf(", k="));
        String[] parts = token.split("\\.");
        String claims = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        assertThat(claims).contains("\"aud\":\"https://fcm.googleapis.com\"").contains("\"exp\":1800043200");
        Signature verify = Signature.getInstance("SHA256withECDSAinP1363Format");
        verify.initVerify(kp.getPublic());
        verify.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
        assertThat(verify.verify(Base64.getUrlDecoder().decode(parts[2]))).isTrue();
    }
}
