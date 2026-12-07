package app.fitnesscoach.food;

import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.food.rules.FoodProfile;
import app.fitnesscoach.food.rules.FoodProfileRepository;
import app.fitnesscoach.food.rules.RuleChecker.Eater;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.member.MemberRepository;
import app.fitnesscoach.member.Sex;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Members, their food profiles and the targets used to split pots. */
@Component
public class FoodMembers {

    /** Used to split a pot when someone has not set targets yet. */
    static final int DEFAULT_KCAL_FEMALE = 1800;
    static final int DEFAULT_KCAL_MALE = 2400;
    static final int DEFAULT_KCAL_UNKNOWN = 2000;

    private final MemberRepository members;
    private final FoodProfileRepository profiles;

    public FoodMembers(MemberRepository members, FoodProfileRepository profiles) {
        this.members = members;
        this.profiles = profiles;
    }

    public Member get(UUID memberId) {
        return members.findById(memberId).orElseThrow(() -> new NotFoundException("Member not found"));
    }

    public List<Member> household(Member me) {
        return members.findByHouseholdIdOrderByCreatedAt(me.getHousehold().getId());
    }

    /** A member of my household by id, or 404 like a missing id. */
    public Member inMyHousehold(Member me, UUID memberId) {
        return members.findById(memberId).filter(me::isInSameHouseholdAs)
                .orElseThrow(() -> new NotFoundException("Member not found"));
    }

    public FoodProfile profile(UUID memberId) {
        return profiles.findById(memberId).orElseGet(() -> new FoodProfile(memberId));
    }

    public Map<UUID, FoodProfile> profiles(List<Member> people) {
        Map<UUID, FoodProfile> found = profiles.findByMemberIdIn(people.stream().map(Member::getId).toList())
                .stream().collect(Collectors.toMap(FoodProfile::getMemberId, Function.identity()));
        return people.stream().collect(Collectors.toMap(Member::getId,
                m -> found.getOrDefault(m.getId(), new FoodProfile(m.getId()))));
    }

    public List<Eater> eaters(List<Member> people) {
        Map<UUID, FoodProfile> byId = profiles(people);
        return people.stream().map(m -> new Eater(m.getId(), m.getDisplayName(), byId.get(m.getId()).getRules(),
                byId.get(m.getId()).getDislikes())).toList();
    }

    /** Daily calories used to size this person's portions: their saved target, or a default by sex. */
    public BigDecimal kcalForSplitting(Member m, FoodProfile p) {
        if (p.getKcalTarget() != null) {
            return BigDecimal.valueOf(p.getKcalTarget());
        }
        int fallback = m.getSex() == Sex.FEMALE ? DEFAULT_KCAL_FEMALE
                : m.getSex() == Sex.MALE ? DEFAULT_KCAL_MALE : DEFAULT_KCAL_UNKNOWN;
        return BigDecimal.valueOf(fallback);
    }

    public LocalDate today(Member member) {
        try {
            return LocalDate.now(ZoneId.of(member.getTimezone()));
        } catch (RuntimeException e) {
            return LocalDate.now(ZoneId.of("Europe/Paris"));
        }
    }
}
