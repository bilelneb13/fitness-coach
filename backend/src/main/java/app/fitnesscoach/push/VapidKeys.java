package app.fitnesscoach.push;

import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import org.springframework.stereotype.Component;

/** This server's VAPID key pair: from configuration, or generated once and stored in the database. */
@Component
public class VapidKeys {

    static final String PUBLIC = "vapid.public";
    static final String PRIVATE = "vapid.private";

    private final PushProperties props;
    private final AppSettingRepository settings;
    private volatile byte[] publicKey;
    private volatile ECPrivateKey privateKey;

    public VapidKeys(PushProperties props, AppSettingRepository settings) {
        this.props = props;
        this.settings = settings;
    }

    public String publicKeyBase64() {
        load();
        return EcKeys.b64(publicKey);
    }

    public byte[] publicKey() {
        load();
        return publicKey;
    }

    public ECPrivateKey privateKey() {
        load();
        return privateKey;
    }

    synchronized void load() {
        if (privateKey != null) {
            return;
        }
        String pub = props.vapidPublicKey();
        String priv = props.vapidPrivateKey();
        if (pub == null || pub.isBlank() || priv == null || priv.isBlank()) {
            pub = settings.findById(PUBLIC).map(AppSetting::getValue).orElse(null);
            priv = settings.findById(PRIVATE).map(AppSetting::getValue).orElse(null);
            if (pub == null || priv == null) {
                KeyPair kp = EcKeys.generate();
                pub = EcKeys.b64(EcKeys.raw((ECPublicKey) kp.getPublic()));
                priv = EcKeys.b64(EcKeys.raw((ECPrivateKey) kp.getPrivate()));
                settings.save(new AppSetting(PUBLIC, pub));
                settings.save(new AppSetting(PRIVATE, priv));
                settings.flush();
            }
        }
        try {
            byte[] pubBytes = EcKeys.b64(pub);
            EcKeys.publicKey(pubBytes);
            this.privateKey = EcKeys.privateKey(EcKeys.b64(priv));
            this.publicKey = pubBytes;
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("The VAPID keys are not valid P-256 keys", e);
        }
    }
}
