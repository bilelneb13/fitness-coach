package app.fitnesscoach.food.plan;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.ConflictException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.food.FoodMembers;
import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodCatalog;
import app.fitnesscoach.food.catalog.FoodLibrary;
import app.fitnesscoach.food.nutrition.Macros;
import app.fitnesscoach.food.nutrition.MealTiming;
import app.fitnesscoach.food.nutrition.MealType;
import app.fitnesscoach.food.nutrition.PortionSplitter;
import app.fitnesscoach.food.nutrition.ProteinTopUp;
import app.fitnesscoach.food.plan.PlanViews.CookPreview;
import app.fitnesscoach.food.plan.PlanViews.CookRequest;
import app.fitnesscoach.food.plan.PlanViews.CookSummary;
import app.fitnesscoach.food.plan.PlanViews.DayView;
import app.fitnesscoach.food.plan.PlanViews.Estimate;
import app.fitnesscoach.food.plan.PlanViews.ExtraLine;
import app.fitnesscoach.food.plan.PlanViews.ExtraRequest;
import app.fitnesscoach.food.plan.PlanViews.MemberRef;
import app.fitnesscoach.food.plan.PlanViews.PortionLine;
import app.fitnesscoach.food.plan.PlanViews.PortionPreview;
import app.fitnesscoach.food.plan.PlanViews.PortionRequest;
import app.fitnesscoach.food.plan.PlanViews.Targets;
import app.fitnesscoach.food.plan.PlanViews.WeekView;
import app.fitnesscoach.food.plan.PlanViews.WheySuggestion;
import app.fitnesscoach.food.recipe.Recipe;
import app.fitnesscoach.food.recipe.RecipeMath;
import app.fitnesscoach.food.recipe.RecipeRepository;
import app.fitnesscoach.food.recipe.RecipeService;
import app.fitnesscoach.food.rules.FoodProfile;
import app.fitnesscoach.food.rules.FoodRule;
import app.fitnesscoach.food.rules.RuleChecker;
import app.fitnesscoach.food.rules.RuleChecker.Eater;
import app.fitnesscoach.member.Member;
import app.fitnesscoach.training.session.TimeSlot;
import app.fitnesscoach.training.session.WorkoutSession;
import app.fitnesscoach.training.session.WorkoutSessionRepository;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The household's meal plan. Pots and portions are shared by the household; extras and the day's totals are
 * private to each person. Either person may declare a change on either's portion (logging on their behalf).
 */
@Service
public class PlanService {

    private static final int MAX_WEEK_SPAN_DAYS = 6;

    private final CookRepository cooks;
    private final PortionRepository portions;
    private final FoodExtraRepository extras;
    private final RecipeRepository recipeRepository;
    private final RecipeService recipes;
    private final FoodLibrary library;
    private final FoodMembers members;
    private final WorkoutSessionRepository sessions;

    public PlanService(CookRepository cooks, PortionRepository portions, FoodExtraRepository extras,
                       RecipeRepository recipeRepository, RecipeService recipes, FoodLibrary library,
                       FoodMembers members, WorkoutSessionRepository sessions) {
        this.cooks = cooks;
        this.portions = portions;
        this.extras = extras;
        this.recipeRepository = recipeRepository;
        this.recipes = recipes;
        this.library = library;
        this.members = members;
        this.sessions = sessions;
    }

    // ---- pots ----

    private record Planned(Recipe recipe, Macros recipeTotal, PortionSplitter.Split split, List<Member> eaters,
                           List<BigDecimal> budgets, List<String> blockers, List<String> notes) {
    }

    private Planned plan(Member me, CookRequest req) {
        Recipe recipe = recipes.load(me, req.recipeId());
        RecipeMath.Result math = recipes.math(recipe);
        if (math.total().kcal().signum() <= 0) {
            throw new BadRequestException("This recipe has no calories yet: add or match its ingredients first");
        }
        List<Member> household = members.household(me);
        Map<UUID, FoodProfile> profiles = members.profiles(household);
        List<Member> eaters = new ArrayList<>();
        List<BigDecimal> budgets = new ArrayList<>();
        for (PortionRequest p : req.portions()) {
            Member m = household.stream().filter(h -> h.getId().equals(p.memberId())).findFirst()
                    .orElseThrow(() -> new NotFoundException("Member not found"));
            if (p.date().isBefore(req.cookDate())) {
                throw new BadRequestException("A portion can't be eaten before the pot is cooked");
            }
            if (p.date().isAfter(req.cookDate().plusDays(MAX_WEEK_SPAN_DAYS))) {
                throw new BadRequestException("Keep portions within 6 days of cooking");
            }
            eaters.add(m);
            budgets.add(members.kcalForSplitting(m, profiles.get(m.getId())).multiply(p.meal().dayShare()));
        }
        Set<UUID> eaterIds = eaters.stream().map(Member::getId).collect(Collectors.toSet());
        List<Eater> ruled = members.eaters(household).stream().filter(e -> eaterIds.contains(e.memberId())).toList();
        List<Food> foods = recipes.foods(recipe);
        List<String> blockers = RuleChecker.violations(foods, ruled).stream().map(RuleChecker.Violation::message)
                .distinct().toList();
        List<String> notes = new ArrayList<>(RuleChecker.dislikes(foods, ruled).stream()
                .map(d -> "%s doesn't like %s".formatted(d.memberName(), d.foodName().toLowerCase())).distinct()
                .toList());
        for (Member m : eaters.stream().distinct().toList()) {
            if (profiles.get(m.getId()).getKcalTarget() == null) {
                notes.add("%s has no calorie target yet, so a default was used for their portions."
                        .formatted(m.getDisplayName()));
            }
        }
        PortionSplitter.Split split;
        try {
            split = PortionSplitter.split(math.total().kcal(), budgets, req.scale());
        } catch (IllegalArgumentException e) {
            throw new BadRequestException(e.getMessage());
        }
        if (split.potTooSmall()) {
            notes.add("The pot is smaller than everyone's portions: each portion is a bit below its target.");
        }
        return new Planned(recipe, math.total(), split, eaters, budgets, blockers, notes);
    }

    @Transactional(readOnly = true)
    public CookPreview preview(UUID memberId, CookRequest req) {
        Member me = members.get(memberId);
        Planned p = plan(me, req);
        return toPreview(req, p);
    }

    @Transactional
    public CookSummary create(UUID memberId, CookRequest req) {
        Member me = members.get(memberId);
        Planned p = plan(me, req);
        if (!p.blockers().isEmpty()) {
            throw new BadRequestException(String.join("; ", p.blockers()));
        }
        Set<String> seen = new HashSet<>();
        for (PortionRequest pr : req.portions()) {
            String key = pr.memberId() + "|" + pr.date() + "|" + pr.meal();
            if (!seen.add(key)) {
                throw new BadRequestException("The same person has two portions for one meal");
            }
            if (portions.existsByMemberIdAndEatDateAndMeal(pr.memberId(), pr.date(), pr.meal())) {
                String name = p.eaters().stream().filter(m -> m.getId().equals(pr.memberId())).findFirst()
                        .map(Member::getDisplayName).orElse("Someone");
                throw new ConflictException("%s already has %s planned on %s".formatted(name,
                        pr.meal().name().toLowerCase(), pr.date()));
            }
        }
        Cook cook = new Cook(me.getHousehold().getId(), p.recipe().getId(), req.cookDate(), req.mode(),
                p.split().scale(), me.getId());
        for (int i = 0; i < req.portions().size(); i++) {
            PortionRequest pr = req.portions().get(i);
            cook.addPortion(new Portion(pr.memberId(), pr.date(), pr.meal(), p.split().shares().get(i)));
        }
        cooks.save(cook);
        return summary(cook, p.recipe(), p.recipeTotal(), names(members.household(me)));
    }

    @Transactional
    public void delete(UUID memberId, UUID cookId) {
        Member me = members.get(memberId);
        cooks.delete(loadCook(me, cookId));
    }

    @Transactional
    public CookSummary setUnits(UUID memberId, UUID cookId, BigDecimal totalUnits, String unitName) {
        Member me = members.get(memberId);
        Cook cook = loadCook(me, cookId);
        cook.setUnits(totalUnits, totalUnits == null ? null
                : unitName == null || unitName.isBlank() ? "ladles" : unitName.trim());
        Recipe recipe = recipes.load(me, cook.getRecipeId());
        return summary(cook, recipe, recipes.math(recipe).total(), names(members.household(me)));
    }

    // ---- week ----

    @Transactional(readOnly = true)
    public WeekView week(UUID memberId, LocalDate anyDay) {
        Member me = members.get(memberId);
        LocalDate start = anyDay.with(DayOfWeek.MONDAY);
        LocalDate end = start.plusDays(6);
        List<Member> household = members.household(me);
        Map<UUID, String> names = names(household);

        // Pots cooked this week, plus pots cooked late last week whose portions reach into this one.
        List<Cook> weekCooks = cooks.findByHouseholdIdAndCookDateBetweenOrderByCookDate(me.getHousehold().getId(),
                start.minusDays(MAX_WEEK_SPAN_DAYS), end);
        RecipeCache cache = new RecipeCache();
        List<CookSummary> summaries = new ArrayList<>();
        List<PortionLine> lines = new ArrayList<>();
        for (Cook c : weekCooks) {
            CookSummary s = summary(c, cache.recipe(c.getRecipeId()), cache.total(c.getRecipeId()), names);
            LocalDate first = c.firstMealDate();
            if (!first.isBefore(start) && !first.isAfter(end)) {
                summaries.add(s);
            }
            s.portions().stream().filter(l -> !l.date().isBefore(start) && !l.date().isAfter(end)).forEach(lines::add);
        }
        lines.sort(Comparator.comparing(PortionLine::date).thenComparing(PortionLine::meal)
                .thenComparing(PortionLine::memberName));
        List<MemberRef> refs = household.stream()
                .map(m -> new MemberRef(m.getId(), m.getDisplayName(), m.getId().equals(me.getId()))).toList();
        return new WeekView(start, end, refs, summaries, lines);
    }

    // ---- my day ----

    @Transactional(readOnly = true)
    public DayView day(UUID memberId, LocalDate date) {
        Member me = members.get(memberId);
        FoodProfile profile = members.profile(me.getId());
        Map<UUID, String> names = Map.of(me.getId(), me.getDisplayName());
        RecipeCache cache = new RecipeCache();

        List<PortionLine> mine = portions.findByMemberIdAndEatDate(me.getId(), date).stream()
                .map(p -> line(p, cache.recipe(p.getCook().getRecipeId()), cache.total(p.getCook().getRecipeId()),
                        names))
                .sorted(Comparator.comparing(PortionLine::meal)).toList();
        List<ExtraLine> extraLines = extras.findByMemberIdAndEatDateOrderByCreatedAt(me.getId(), date).stream()
                .map(e -> new ExtraLine(e.getId(), e.getMeal(), e.getKind(), e.getLabel(), e.getMacros()))
                .toList();

        Macros total = Macros.ZERO;
        Map<MealType, BigDecimal> proteinByMeal = new EnumMap<>(MealType.class);
        for (PortionLine l : mine) {
            total = total.plus(l.counted());
            proteinByMeal.merge(l.meal(), l.counted().protein(), BigDecimal::add);
        }
        for (ExtraLine e : extraLines) {
            total = total.plus(e.macros());
            proteinByMeal.merge(e.meal(), e.macros().protein(), BigDecimal::add);
        }
        total = total.rounded();

        Targets targets = new Targets(profile.getKcalTarget(), profile.getProteinTarget(), profile.getCarbsTarget(),
                profile.getFatTarget());
        Macros remaining = null;
        if (profile.hasTargets()) {
            remaining = new Macros(BigDecimal.valueOf(profile.getKcalTarget()).subtract(total.kcal()),
                    nz(profile.getProteinTarget()).subtract(total.protein()),
                    nz(profile.getCarbsTarget()).subtract(total.carbs()),
                    nz(profile.getFatTarget()).subtract(total.fat()));
        }

        List<WorkoutSession> today = sessions.findByMemberIdAndDateBetweenOrderByDateDescStartedAtDesc(me.getId(),
                date, date);
        TimeSlot slot = today.isEmpty() ? me.getDefaultTimeSlot() : today.getFirst().getTimeSlot();
        List<MealTiming.Tip> tips = MealTiming.tips(slot, !today.isEmpty(), proteinByMeal);

        WheySuggestion whey = null;
        if (!profile.getRules().contains(FoodRule.LACTOSE_FREE) && profile.getProteinTarget() != null) {
            int scoops = ProteinTopUp.scoops(BigDecimal.valueOf(profile.getProteinTarget()), total.protein());
            if (scoops > 0) {
                whey = new WheySuggestion(scoops, wheyMacros(scoops));
            }
        }
        boolean onPlan = mine.stream().allMatch(l -> l.status().onPlan());
        boolean eaten = !date.isAfter(members.today(me));
        return new DayView(date, eaten, targets, mine, extraLines, total, remaining, tips, whey, onPlan);
    }

    // ---- declaring changes ----

    @Transactional
    public PortionLine declare(UUID memberId, UUID portionId, PortionStatus status, Estimate replacement) {
        Member me = members.get(memberId);
        Portion p = portions.findById(portionId)
                .filter(x -> x.getCook().getHouseholdId().equals(me.getHousehold().getId()))
                .orElseThrow(() -> new NotFoundException("Portion not found"));
        Macros macros = Macros.ZERO;
        String label = null;
        if (status.replaced()) {
            if (replacement == null) {
                throw new BadRequestException("Say roughly what you ate instead");
            }
            macros = estimate(replacement);
            label = labelOf(replacement, status == PortionStatus.ATE_OUT ? "Meal out" : "Something else");
        }
        p.declare(status, label, macros, me.getId());
        Recipe recipe = recipes.load(me, p.getCook().getRecipeId());
        return line(p, recipe, recipes.math(recipe).total(), names(members.household(me)));
    }

    @Transactional
    public ExtraLine addExtra(UUID memberId, ExtraRequest req) {
        Member me = members.get(memberId);
        FoodExtra extra;
        if (req.foodId() != null && !req.foodId().isBlank()) {
            Food food = library.find(me.getHousehold().getId(), req.foodId())
                    .orElseThrow(() -> new BadRequestException("Unknown food: " + req.foodId()));
            if (req.quantity() == null || req.unit() == null) {
                throw new BadRequestException("Give a quantity and a unit");
            }
            BigDecimal grams;
            try {
                grams = req.unit().toGrams(food, req.quantity());
            } catch (IllegalArgumentException e) {
                throw new BadRequestException(e.getMessage());
            }
            ExtraKind kind = food.id().equals("whey-protein") ? ExtraKind.WHEY : ExtraKind.FOOD;
            extra = new FoodExtra(me.getId(), req.date(), req.meal(), kind, food.name(), Macros.of(food, grams));
        } else if (req.estimate() != null) {
            extra = new FoodExtra(me.getId(), req.date(), req.meal(), ExtraKind.OUTSIDE,
                    labelOf(req.estimate(), "Meal out"), estimate(req.estimate()));
        } else {
            throw new BadRequestException("Pick a food or a rough estimate");
        }
        extras.save(extra);
        return new ExtraLine(extra.getId(), extra.getMeal(), extra.getKind(), extra.getLabel(), extra.getMacros());
    }

    /** One tap on the day's whey suggestion: adds the suggested scoops as a snack. */
    @Transactional
    public ExtraLine addSuggestedWhey(UUID memberId, LocalDate date) {
        DayView day = day(memberId, date);
        if (day.whey() == null) {
            throw new BadRequestException("Your plan already covers your protein target today");
        }
        int scoops = day.whey().scoops();
        FoodExtra extra = new FoodExtra(memberId, date, MealType.SNACK, ExtraKind.WHEY,
                "Whey shake (%d scoop%s)".formatted(scoops, scoops == 1 ? "" : "s"), wheyMacros(scoops));
        extras.save(extra);
        return new ExtraLine(extra.getId(), extra.getMeal(), extra.getKind(), extra.getLabel(), extra.getMacros());
    }

    @Transactional
    public void deleteExtra(UUID memberId, UUID extraId) {
        FoodExtra e = extras.findById(extraId).filter(x -> x.getMemberId().equals(memberId))
                .orElseThrow(() -> new NotFoundException("Item not found"));
        extras.delete(e);
    }

    // ---- helpers ----

    private static Macros wheyMacros(int scoops) {
        Food whey = FoodCatalog.byId("whey-protein").orElseThrow();
        return Macros.of(whey, ProteinTopUp.SCOOP_GRAMS.multiply(BigDecimal.valueOf(scoops))).rounded();
    }

    static Macros estimate(Estimate e) {
        if (e.preset() != null) {
            return e.preset().estimate(e.size());
        }
        if (e.kcal() == null) {
            throw new BadRequestException("Pick a meal type or give rough calories");
        }
        return new Macros(e.kcal(), nz(e.protein()), nz(e.carbs()), nz(e.fat())).rounded();
    }

    private static String labelOf(Estimate e, String fallback) {
        if (e.label() != null && !e.label().isBlank()) {
            return e.label().trim();
        }
        if (e.preset() != null) {
            String size = e.size() == null || e.size() == app.fitnesscoach.food.nutrition.OutsideMeal.Size.NORMAL
                    ? "" : " (" + e.size().name().toLowerCase() + ")";
            return e.preset().label() + size;
        }
        return fallback;
    }

    private static BigDecimal nz(Number n) {
        if (n == null) {
            return BigDecimal.ZERO;
        }
        return n instanceof BigDecimal b ? b : new BigDecimal(n.toString());
    }

    private Cook loadCook(Member me, UUID cookId) {
        return cooks.findById(cookId).filter(c -> c.getHouseholdId().equals(me.getHousehold().getId()))
                .orElseThrow(() -> new NotFoundException("Not found in the plan"));
    }

    private static Map<UUID, String> names(List<Member> people) {
        return people.stream().collect(Collectors.toMap(Member::getId, Member::getDisplayName));
    }

    private CookPreview toPreview(CookRequest req, Planned p) {
        Macros pot = p.recipeTotal().times(p.split().scale());
        List<PortionPreview> previews = new ArrayList<>();
        for (int i = 0; i < req.portions().size(); i++) {
            PortionRequest pr = req.portions().get(i);
            BigDecimal share = p.split().shares().get(i);
            previews.add(new PortionPreview(pr.memberId(), p.eaters().get(i).getDisplayName(), pr.date(), pr.meal(),
                    share, pot.times(share).rounded(), p.budgets().get(i).setScale(0, java.math.RoundingMode.HALF_UP)));
        }
        return new CookPreview(p.split().scale(), pot.rounded(), previews, p.split().spare(), p.split().potTooSmall(),
                p.blockers(), p.notes());
    }

    private CookSummary summary(Cook c, Recipe recipe, Macros recipeTotal, Map<UUID, String> names) {
        List<PortionLine> lines = c.getPortions().stream().map(p -> line(p, recipe, recipeTotal, names)).toList();
        BigDecimal used = c.getPortions().stream().map(Portion::getShare).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CookSummary(c.getId(), c.getRecipeId(), recipe == null ? "Deleted recipe" : recipe.getName(),
                c.getMode(), c.getCookDate(), c.getScale(), BigDecimal.ONE.subtract(used), c.getTotalUnits(),
                c.getUnitName(), lines);
    }

    private PortionLine line(Portion p, Recipe recipe, Macros recipeTotal, Map<UUID, String> names) {
        Cook c = p.getCook();
        Macros planned = recipeTotal.times(c.getScale()).times(p.getShare());
        Macros counted = p.getStatus().replaced() ? p.getReplacement() : planned.times(p.getStatus().factor());
        return new PortionLine(p.getId(), c.getId(), c.getRecipeId(), recipe == null ? "Deleted recipe"
                : recipe.getName(), c.getMode(), p.getMemberId(), names.getOrDefault(p.getMemberId(), "Someone"),
                p.getEatDate(), p.getMeal(), p.getShare(), PortionSplitter.units(p.getShare(), c.getTotalUnits()),
                c.getUnitName(), planned.rounded(), p.getStatus(), counted.rounded(), p.getReplacementLabel());
    }

    /** Loads each recipe and its macros once per request. */
    private final class RecipeCache {
        private final Map<UUID, Recipe> byId = new HashMap<>();
        private final Map<UUID, Macros> totals = new HashMap<>();

        Recipe recipe(UUID id) {
            return byId.computeIfAbsent(id, k -> recipeRepository.findById(k).orElse(null));
        }

        Macros total(UUID id) {
            return totals.computeIfAbsent(id, k -> {
                Recipe r = recipe(k);
                return r == null ? Macros.ZERO : recipes.math(r).total();
            });
        }
    }
}
