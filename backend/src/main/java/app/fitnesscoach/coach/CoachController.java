package app.fitnesscoach.coach;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.coach.CoachService.CheckinView;
import app.fitnesscoach.coach.CoachService.Decision;
import app.fitnesscoach.coach.CoachService.NoteView;
import app.fitnesscoach.coach.CoachService.Summary;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Your weekly check-in. Only ever your own: nobody can read or decide someone else's. */
@RestController
@RequestMapping("/api/coach")
public class CoachController {

    private final CoachService service;

    public CoachController(CoachService service) {
        this.service = service;
    }

    /** The week's check-in. Brings its proposals up to date, so it is a POST-free but not read-only call. */
    @GetMapping("/checkin")
    public CheckinView checkin(CurrentMember me) {
        return service.checkin(me.id());
    }

    @GetMapping("/summary")
    public Summary summary(CurrentMember me) {
        return service.summary(me.id());
    }

    /** Writes the coach's note for the week (once; later calls return the same note). */
    @PostMapping("/checkin/note")
    public NoteView note(CurrentMember me) {
        return service.note(me.id());
    }

    @PostMapping("/proposals/{id}/accept")
    public Decision accept(CurrentMember me, @PathVariable UUID id) {
        return service.accept(me.id(), id);
    }

    @PostMapping("/proposals/{id}/reject")
    public Decision reject(CurrentMember me, @PathVariable UUID id) {
        return service.reject(me.id(), id);
    }
}
