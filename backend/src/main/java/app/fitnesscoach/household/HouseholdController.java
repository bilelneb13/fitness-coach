package app.fitnesscoach.household;

import app.fitnesscoach.auth.CurrentMember;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.member.Goal;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.member.MemberRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The household as its members see it. Shows names and goals only, never body data:
 * body data goes through {@code BodyDataService}, which applies each person's sharing settings.
 */
@RestController
@RequestMapping("/api/household")
public class HouseholdController {

    private final MemberRepository members;

    private final DashboardService dashboard;

    /** Both people's week: completion and personal bests only, never body data. */
    @GetMapping("/dashboard")
    public DashboardService.Dashboard dashboard(CurrentMember me) {
        return dashboard.dashboard(me.id());
    }

    public HouseholdController(MemberRepository members, DashboardService dashboard) {
        this.members = members;
        this.dashboard = dashboard;
    }

    public record MemberSummary(UUID id, String displayName, Goal goal, boolean me) {
    }

    public record HouseholdResponse(UUID id, String name, String inviteCode, List<MemberSummary> members) {
    }

    @GetMapping
    @Transactional(readOnly = true)
    public HouseholdResponse get(CurrentMember me) {
        Household household = load(me).getHousehold();
        List<MemberSummary> list = members.findByHouseholdIdOrderByCreatedAt(household.getId()).stream()
                .map(m -> new MemberSummary(m.getId(), m.getDisplayName(), m.getGoal(), m.getId().equals(me.id())))
                .toList();
        return new HouseholdResponse(household.getId(), household.getName(), household.getInviteCode(), list);
    }

    /** Replaces the invite code, so an old one that leaked stops working. */
    @PostMapping("/invite-code")
    @Transactional
    public HouseholdResponse regenerateInviteCode(CurrentMember me) {
        load(me).getHousehold().setInviteCode(InviteCodes.generate());
        return get(me);
    }

    private Member load(CurrentMember me) {
        return members.findById(me.id()).orElseThrow(() -> new NotFoundException("Member not found"));
    }
}
