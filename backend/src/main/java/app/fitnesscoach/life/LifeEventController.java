package app.fitnesscoach.life;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.life.LifeEventService.Ended;
import app.fitnesscoach.life.LifeEventService.EventView;
import app.fitnesscoach.life.LifeEventService.Options;
import app.fitnesscoach.life.LifeEventService.StartRequest;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Injury, illness and travel. Only ever your own. */
@RestController
@RequestMapping("/api/life-events")
public class LifeEventController {

    private final LifeEventService service;

    public LifeEventController(LifeEventService service) {
        this.service = service;
    }

    @GetMapping("/options")
    public Options options() {
        return service.options();
    }

    @GetMapping("/active")
    public List<EventView> active(CurrentMember me) {
        return service.active(me.id());
    }

    @PostMapping("/preview")
    public EventView preview(CurrentMember me, @RequestBody StartRequest body) {
        return service.preview(me.id(), body);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventView start(CurrentMember me, @RequestBody StartRequest body) {
        return service.start(me.id(), body);
    }

    @PostMapping("/{id}/maintenance")
    public EventView maintenance(CurrentMember me, @PathVariable UUID id) {
        return service.eatAtMaintenance(me.id(), id);
    }

    @PostMapping("/{id}/end")
    public Ended end(CurrentMember me, @PathVariable UUID id) {
        return service.end(me.id(), id);
    }
}
