package app.fitnesscoach.member;

import app.fitnesscoach.auth.CurrentMember;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in person's own profile. Only its owner can read or change it in full. */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ProfileResponse get(CurrentMember me) {
        return ProfileResponse.of(profileService.get(me.id()));
    }

    @PutMapping
    public ProfileResponse update(CurrentMember me, @Valid @RequestBody ProfileUpdate update) {
        return ProfileResponse.of(profileService.update(me.id(), update));
    }

    public record Sharing(boolean weight, boolean measurements) {
    }

    public record ProfileUpdate(
            @NotBlank @Size(max = 60) String displayName,
            @NotNull Goal goal,
            Sex sex,
            @Min(1920) @Max(2020) Integer birthYear,
            @DecimalMin("100") @DecimalMax("250") BigDecimal heightCm,
            @NotBlank String timezone,
            @NotNull CoachTone coachTone,
            @NotNull Sharing sharing,
            Experience experience,
            @Min(1) @Max(7) Integer trainingDays) {
    }

    public record ProfileResponse(
            UUID id,
            String email,
            String displayName,
            Goal goal,
            Sex sex,
            Integer birthYear,
            BigDecimal heightCm,
            String timezone,
            CoachTone coachTone,
            Sharing sharing,
            Experience experience,
            Integer trainingDays,
            boolean setupDone) {

        public static ProfileResponse of(Member m) {
            return new ProfileResponse(m.getId(), m.getEmail(), m.getDisplayName(), m.getGoal(), m.getSex(),
                    m.getBirthYear(), m.getHeightCm(), m.getTimezone(), m.getCoachTone(),
                    new Sharing(m.getSharing().isWeight(), m.getSharing().isMeasurements()),
                    m.getExperience(), m.getTrainingDays(), m.isSetupDone());
        }
    }
}
