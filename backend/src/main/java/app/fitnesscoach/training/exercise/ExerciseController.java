package app.fitnesscoach.training.exercise;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.training.TrainingMembers;
import app.fitnesscoach.training.session.SessionService;
import app.fitnesscoach.training.session.SessionViews.HistoryEntry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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

@RestController
@RequestMapping("/api/exercises")
public class ExerciseController {

    private final ExerciseLibrary library;
    private final SessionService sessions;
    private final TrainingMembers members;

    public ExerciseController(ExerciseLibrary library, SessionService sessions, TrainingMembers members) {
        this.library = library;
        this.sessions = sessions;
        this.members = members;
    }

    public record CustomExerciseRequest(
            @NotBlank @Size(max = 80) String name,
            @NotNull Muscle primaryMuscle,
            @NotNull MovementPattern pattern,
            @NotNull Equipment equipment) {
    }

    @GetMapping
    public List<Exercise> all(CurrentMember me) {
        return library.all(household(me));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Exercise create(CurrentMember me, @Valid @RequestBody CustomExerciseRequest body) {
        return library.createCustom(household(me), body.name(), body.primaryMuscle(), body.pattern(), body.equipment());
    }

    /** "Machine busy or missing": alternatives for the same muscle and movement. */
    @GetMapping("/{id}/alternatives")
    public List<Exercise> alternatives(CurrentMember me, @PathVariable String id) {
        return library.alternatives(household(me), id);
    }

    /** Steps and common mistakes. Empty lists for a custom exercise. */
    @GetMapping("/{id}/guide")
    public ExerciseGuides.Guide guide(CurrentMember me, @PathVariable String id) {
        return ExerciseGuides.of(library.get(household(me), id).id());
    }

    /** Your own history for this exercise, newest first. */
    @GetMapping("/{id}/history")
    public List<HistoryEntry> history(CurrentMember me, @PathVariable String id) {
        return sessions.history(me.id(), id);
    }

    private UUID household(CurrentMember me) {
        return members.get(me.id()).getHousehold().getId();
    }
}
