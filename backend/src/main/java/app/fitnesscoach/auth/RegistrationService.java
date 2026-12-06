package app.fitnesscoach.auth;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.ConflictException;
import app.fitnesscoach.config.CoachProperties;
import app.fitnesscoach.household.Household;
import app.fitnesscoach.household.HouseholdRepository;
import app.fitnesscoach.household.InviteCodes;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.member.MemberRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Sign-up. Without an invite code a new household is created (if allowed by
 * {@code coach.allow-new-households}); with one, the person joins that household.
 */
@Service
public class RegistrationService {

    private final MemberRepository members;
    private final HouseholdRepository households;
    private final PasswordEncoder passwordEncoder;
    private final CoachProperties properties;

    public RegistrationService(MemberRepository members, HouseholdRepository households,
                               PasswordEncoder passwordEncoder, CoachProperties properties) {
        this.members = members;
        this.households = households;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    public record Registration(String email, String password, String displayName,
                               String householdName, String inviteCode) {
    }

    @Transactional
    public Member register(Registration r) {
        String email = Emails.normalize(r.email());
        if (members.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        Household household = hasText(r.inviteCode()) ? join(r.inviteCode()) : createHousehold(r);
        Member member = new Member(household, email, passwordEncoder.encode(r.password()), r.displayName().trim());
        return members.save(member);
    }

    private Household join(String inviteCode) {
        Household household = households.findByInviteCode(InviteCodes.normalize(inviteCode))
                .orElseThrow(() -> new BadRequestException("This invite code is not valid"));
        if (members.countByHouseholdId(household.getId()) >= properties.maxHouseholdMembers()) {
            throw new ConflictException("This household is full");
        }
        return household;
    }

    private Household createHousehold(Registration r) {
        if (!properties.allowNewHouseholds()) {
            throw new BadRequestException("Sign-up needs an invite code from an existing household member");
        }
        String name = hasText(r.householdName()) ? r.householdName().trim() : r.displayName().trim() + "'s household";
        return households.save(new Household(name, InviteCodes.generate()));
    }

    private static boolean hasText(String s) {
        return s != null && !s.isBlank();
    }
}
