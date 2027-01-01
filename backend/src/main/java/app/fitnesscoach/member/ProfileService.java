package app.fitnesscoach.member;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.member.ProfileController.ProfileUpdate;
import app.fitnesscoach.member.SetupController.SetupAnswers;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final MemberRepository members;

    public ProfileService(MemberRepository members) {
        this.members = members;
    }

    @Transactional(readOnly = true)
    public Member get(UUID memberId) {
        return members.findById(memberId).orElseThrow(() -> new NotFoundException("Profile not found"));
    }

    @Transactional
    public Member update(UUID memberId, ProfileUpdate update) {
        try {
            ZoneId.of(update.timezone());
        } catch (DateTimeException e) {
            throw new BadRequestException("Unknown time zone: " + update.timezone());
        }
        Member m = get(memberId);
        m.setDisplayName(update.displayName().trim());
        m.setGoal(update.goal());
        m.setSex(update.sex());
        m.setBirthYear(update.birthYear());
        m.setHeightCm(update.heightCm());
        m.setTimezone(update.timezone());
        m.setCoachTone(update.coachTone());
        m.getSharing().setWeight(update.sharing().weight());
        m.getSharing().setMeasurements(update.sharing().measurements());
        m.setExperience(update.experience());
        m.setTrainingDays(update.trainingDays());
        return m;
    }

    @Transactional
    public Member answerSetup(UUID memberId, SetupAnswers answers) {
        Member m = get(memberId);
        if (answers.goal() != null) {
            m.setGoal(answers.goal());
        }
        if (answers.experience() != null) {
            m.setExperience(answers.experience());
        }
        if (answers.trainingDays() != null) {
            m.setTrainingDays(answers.trainingDays());
        }
        if (answers.defaultTimeSlot() != null) {
            m.setDefaultTimeSlot(answers.defaultTimeSlot());
        }
        return m;
    }

    @Transactional
    public Member finishSetup(UUID memberId) {
        Member m = get(memberId);
        m.finishSetup();
        return m;
    }
}
