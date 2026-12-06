package app.fitnesscoach.training;

import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.member.MemberRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Loads the signed-in member for training services, and knows their local date. */
@Component
public class TrainingMembers {

    private final MemberRepository members;

    public TrainingMembers(MemberRepository members) {
        this.members = members;
    }

    public Member get(UUID memberId) {
        return members.findById(memberId).orElseThrow(() -> new NotFoundException("Member not found"));
    }

    public LocalDate today(Member member) {
        try {
            return LocalDate.now(ZoneId.of(member.getTimezone()));
        } catch (RuntimeException e) {
            return LocalDate.now(ZoneId.of("Europe/Paris"));
        }
    }
}
