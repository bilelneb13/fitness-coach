package app.fitnesscoach.member;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.member.ProfileController.ProfileResponse;
import app.fitnesscoach.training.session.TimeSlot;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The questions a person answers once, the first time they open the app. */
@RestController
@RequestMapping("/api/setup")
public class SetupController {

    private final ProfileService profiles;

    public SetupController(ProfileService profiles) {
        this.profiles = profiles;
    }

    /** Every question can be skipped. Null leaves what is there. */
    public record SetupAnswers(Goal goal, Experience experience, @Min(1) @Max(7) Integer trainingDays,
                               TimeSlot defaultTimeSlot) {
    }

    @PutMapping
    public ProfileResponse answer(CurrentMember me, @Valid @RequestBody SetupAnswers answers) {
        return ProfileResponse.of(profiles.answerSetup(me.id(), answers));
    }

    /** Finished or skipped: don't show it again. */
    @PostMapping("/done")
    public ProfileResponse done(CurrentMember me) {
        return ProfileResponse.of(profiles.finishSetup(me.id()));
    }
}
