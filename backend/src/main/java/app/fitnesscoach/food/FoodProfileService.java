package app.fitnesscoach.food;

import app.fitnesscoach.body.BodyDataService;
import app.fitnesscoach.body.BodyDataService.VisibleEntry;
import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.food.nutrition.ActivityLevel;
import app.fitnesscoach.food.nutrition.TargetCalculator;
import app.fitnesscoach.food.rules.FoodProfile;
import app.fitnesscoach.food.rules.FoodProfileRepository;
import app.fitnesscoach.food.rules.FoodRule;
import app.fitnesscoach.member.Member;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Your own food settings and targets. Nobody else can read them. */
@Service
public class FoodProfileService {

    private static final int WEIGHT_LOOKBACK_DAYS = 30;

    private final FoodMembers members;
    private final FoodProfileRepository profiles;
    private final BodyDataService bodyData;

    public FoodProfileService(FoodMembers members, FoodProfileRepository profiles, BodyDataService bodyData) {
        this.members = members;
        this.profiles = profiles;
        this.bodyData = bodyData;
    }

    public record Option(String key, String label) {
    }

    public record Targets(Integer kcal, Integer protein, Integer carbs, Integer fat) {
    }

    public record Suggestion(TargetCalculator.Targets targets, int restingKcal, int maintenanceKcal,
                             int adjustmentKcal, BigDecimal weightKg, List<String> notes) {
    }

    public record ProfileView(Set<FoodRule> rules, List<String> dislikes, ActivityLevel activityLevel,
                              BigDecimal goalPacePct, String goal, Targets targets, Suggestion suggestion,
                              String suggestionMissing, List<Option> ruleOptions, List<Option> activityOptions) {
    }

    public record SettingsUpdate(Set<FoodRule> rules, List<String> dislikes, ActivityLevel activityLevel,
                                 BigDecimal goalPacePct) {
    }

    @Transactional(readOnly = true)
    public ProfileView get(UUID memberId) {
        Member me = members.get(memberId);
        return view(me, members.profile(memberId));
    }

    @Transactional
    public ProfileView updateSettings(UUID memberId, SettingsUpdate u) {
        Member me = members.get(memberId);
        FoodProfile p = loadOrCreate(memberId);
        p.updateSettings(u.rules() == null ? Set.of() : u.rules(), u.dislikes() == null ? List.of() : u.dislikes(),
                u.activityLevel() == null ? ActivityLevel.MODERATE : u.activityLevel(), u.goalPacePct());
        return view(me, p);
    }

    @Transactional
    public ProfileView setTargets(UUID memberId, Targets t) {
        Member me = members.get(memberId);
        FoodProfile p = loadOrCreate(memberId);
        if (t.kcal() == null) {
            p.setTargets(null, null, null, null);
        } else {
            p.setTargets(t.kcal(), t.protein(), t.carbs(), t.fat());
        }
        return view(me, p);
    }

    /** One tap: save the calculated targets. */
    @Transactional
    public ProfileView acceptSuggestion(UUID memberId) {
        Member me = members.get(memberId);
        FoodProfile p = loadOrCreate(memberId);
        Suggestion s = suggestion(me, p).orElseThrow(() -> new BadRequestException(missingReason(me)));
        p.setTargets(s.targets().kcal(), s.targets().protein(), s.targets().carbs(), s.targets().fat());
        return view(me, p);
    }

    private FoodProfile loadOrCreate(UUID memberId) {
        return profiles.findById(memberId).orElseGet(() -> profiles.save(new FoodProfile(memberId)));
    }

    private ProfileView view(Member me, FoodProfile p) {
        Optional<Suggestion> s = suggestion(me, p);
        return new ProfileView(p.getRules(), p.getDislikes(), p.getActivityLevel(), p.getGoalPacePct(),
                me.getGoal().name(), new Targets(p.getKcalTarget(), p.getProteinTarget(), p.getCarbsTarget(),
                p.getFatTarget()), s.orElse(null), s.isPresent() ? null : missingReason(me),
                Arrays.stream(FoodRule.values()).map(r -> new Option(r.name(), r.label())).toList(),
                Arrays.stream(ActivityLevel.values()).map(a -> new Option(a.name(), a.description())).toList());
    }

    private Optional<Suggestion> suggestion(Member me, FoodProfile p) {
        Optional<BigDecimal> weight = latestOwnWeight(me);
        if (me.getSex() == null || me.getBirthYear() == null || me.getHeightCm() == null || weight.isEmpty()) {
            return Optional.empty();
        }
        int age = members.today(me).getYear() - me.getBirthYear();
        var result = TargetCalculator.calculate(new TargetCalculator.Inputs(me.getSex(), age, me.getHeightCm(),
                weight.get(), p.getActivityLevel(), me.getGoal(), p.getGoalPacePct()));
        return Optional.of(new Suggestion(result.targets(), result.restingKcal(), result.maintenanceKcal(),
                result.adjustmentKcal(), weight.get(), result.notes()));
    }

    private String missingReason(Member me) {
        if (me.getSex() == null || me.getBirthYear() == null || me.getHeightCm() == null) {
            return "Add your sex, birth year and height in your profile to get calculated targets.";
        }
        return "Log your weight (in the last 30 days) to get calculated targets.";
    }

    /** Your own latest weight, read through the privacy layer like every other body data read. */
    private Optional<BigDecimal> latestOwnWeight(Member me) {
        LocalDate today = members.today(me);
        List<VisibleEntry> entries = bodyData.list(me.getId(), me.getId(), today.minusDays(WEIGHT_LOOKBACK_DAYS),
                today).entries();
        for (int i = entries.size() - 1; i >= 0; i--) {
            if (entries.get(i).weightKg() != null) {
                return Optional.of(entries.get(i).weightKg());
            }
        }
        return Optional.empty();
    }
}
