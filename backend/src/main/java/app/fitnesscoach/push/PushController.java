package app.fitnesscoach.push;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.push.NotificationService.SentView;
import app.fitnesscoach.push.NotificationService.Settings;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Your devices and notification settings. */
@RestController
@RequestMapping("/api/notifications")
public class PushController {

    private final NotificationService service;
    private final VapidKeys keys;

    public PushController(NotificationService service, VapidKeys keys) {
        this.service = service;
        this.keys = keys;
    }

    public record Config(String publicKey, int devices, Settings settings) {
    }

    public record Keys(@NotBlank @Size(max = 200) String p256dh, @NotBlank @Size(max = 100) String auth) {
    }

    public record SubscriptionRequest(@NotBlank @Size(max = 1000) String endpoint, @NotNull @Valid Keys keys) {
    }

    public record EndpointRequest(@NotBlank String endpoint) {
    }

    public record SettingsRequest(boolean on, @NotNull LocalTime quietStart, @NotNull LocalTime quietEnd,
                                  @NotNull LocalTime morningAt, @NotNull LocalTime eveningAt) {
    }

    public record TestResult(int delivered) {
    }

    @GetMapping("/config")
    public Config config(CurrentMember me) {
        return new Config(keys.publicKeyBase64(), service.deviceCount(me.id()), service.settings(me.id()));
    }

    @PostMapping("/subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void subscribe(CurrentMember me, @Valid @RequestBody SubscriptionRequest body,
                          @RequestHeader(value = "User-Agent", required = false) String userAgent) {
        service.subscribe(me.id(), body.endpoint(), body.keys().p256dh(), body.keys().auth(), userAgent);
    }

    @PostMapping("/subscriptions/remove")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(CurrentMember me, @Valid @RequestBody EndpointRequest body) {
        service.unsubscribe(me.id(), body.endpoint());
    }

    @PostMapping("/test")
    public TestResult test(CurrentMember me) {
        return new TestResult(service.test(me.id()));
    }

    @GetMapping("/settings")
    public Settings settings(CurrentMember me) {
        return service.settings(me.id());
    }

    @PutMapping("/settings")
    public Settings update(CurrentMember me, @Valid @RequestBody SettingsRequest b) {
        return service.update(me.id(), new Settings(b.on(), b.quietStart(), b.quietEnd(), b.morningAt(), b.eveningAt()));
    }

    @GetMapping("/recent")
    public List<SentView> recent(CurrentMember me) {
        return service.recent(me.id());
    }
}
