package app.fitnesscoach.food.recipe;

import app.fitnesscoach.common.BadRequestException;
import app.fitnesscoach.common.ConflictException;
import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.food.FoodMembers;
import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodLibrary;
import app.fitnesscoach.food.nutrition.Macros;
import app.fitnesscoach.food.plan.CookRepository;
import app.fitnesscoach.food.recipe.RecipeViews.IngredientInput;
import app.fitnesscoach.food.recipe.RecipeViews.IngredientView;
import app.fitnesscoach.food.recipe.RecipeViews.ParsePreview;
import app.fitnesscoach.food.recipe.RecipeViews.ParsedLineView;
import app.fitnesscoach.food.recipe.RecipeViews.RecipeInput;
import app.fitnesscoach.food.recipe.RecipeViews.RecipeSummary;
import app.fitnesscoach.food.recipe.RecipeViews.RecipeView;
import app.fitnesscoach.food.rules.RuleChecker;
import app.fitnesscoach.food.rules.RuleChecker.Eater;
import app.fitnesscoach.member.Member;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Household recipes. Everyone in the household reads and edits them; nobody outside sees them. */
@Service
public class RecipeService {

    private final RecipeRepository recipes;
    private final CookRepository cooks;
    private final FoodLibrary library;
    private final FoodMembers members;

    public RecipeService(RecipeRepository recipes, CookRepository cooks, FoodLibrary library, FoodMembers members) {
        this.recipes = recipes;
        this.cooks = cooks;
        this.library = library;
        this.members = members;
    }

    @Transactional(readOnly = true)
    public List<RecipeSummary> list(UUID memberId) {
        Member me = members.get(memberId);
        List<Eater> eaters = members.eaters(members.household(me));
        return recipes.findByHouseholdIdOrderByName(me.getHousehold().getId()).stream()
                .map(r -> summary(r, eaters)).toList();
    }

    @Transactional(readOnly = true)
    public RecipeView get(UUID memberId, UUID recipeId) {
        Member me = members.get(memberId);
        return view(load(me, recipeId), members.eaters(members.household(me)));
    }

    @Transactional
    public RecipeView create(UUID memberId, RecipeInput in) {
        Member me = members.get(memberId);
        Recipe r = new Recipe(me.getHousehold().getId(), me.getId(),
                in.source() == null ? RecipeSource.OWN : in.source());
        apply(me, r, in);
        recipes.save(r);
        return view(r, members.eaters(members.household(me)));
    }

    @Transactional
    public RecipeView update(UUID memberId, UUID recipeId, RecipeInput in) {
        Member me = members.get(memberId);
        Recipe r = load(me, recipeId);
        apply(me, r, in);
        return view(r, members.eaters(members.household(me)));
    }

    @Transactional
    public void delete(UUID memberId, UUID recipeId) {
        Member me = members.get(memberId);
        Recipe r = load(me, recipeId);
        if (cooks.existsByRecipeId(r.getId())) {
            throw new ConflictException("This recipe is in the meal plan. Remove it from the plan first.");
        }
        recipes.delete(r);
    }

    @Transactional(readOnly = true)
    public ParsePreview parse(UUID memberId, String text) {
        Member me = members.get(memberId);
        List<Food> foods = library.all(me.getHousehold().getId());
        List<RecipeTextParser.ParsedLine> parsed = RecipeTextParser.parse(text, foods);
        List<RecipeMath.Line> lines = parsed.stream()
                .map(p -> new RecipeMath.Line(p.problem() == null ? p.food() : null, p.quantity(), p.unit(),
                        p.text()))
                .toList();
        RecipeMath.Result math = RecipeMath.compute(lines);
        List<ParsedLineView> views = new ArrayList<>();
        for (int i = 0; i < parsed.size(); i++) {
            var p = parsed.get(i);
            var m = math.lines().get(i);
            views.add(new ParsedLineView(p.text(), p.food() == null ? null : p.food().id(),
                    p.food() == null ? null : p.food().name(), p.confidence(), p.quantity(), p.unit(),
                    p.food() == null ? null : p.food().pieceName(), m.grams(), m.macros(), p.problem()));
        }
        List<Food> matched = parsed.stream().map(RecipeTextParser.ParsedLine::food).filter(Objects::nonNull).toList();
        List<String> warnings = RuleChecker.violations(matched, members.eaters(members.household(me))).stream()
                .map(RuleChecker.Violation::message).distinct().toList();
        return new ParsePreview(views, math.total().rounded(), warnings);
    }

    // ---- shared with planning and suggestions ----

    public Recipe load(Member me, UUID recipeId) {
        return recipes.findById(recipeId).filter(r -> r.getHouseholdId().equals(me.getHousehold().getId()))
                .orElseThrow(() -> new NotFoundException("Recipe not found"));
    }

    public RecipeMath.Result math(Recipe r) {
        Map<String, Food> foods = foodsOf(r);
        return RecipeMath.compute(r.getIngredients().stream()
                .map(i -> new RecipeMath.Line(i.getFoodId() == null ? null : foods.get(i.getFoodId()), i.getQuantity(),
                        i.getUnit(), i.getLabel()))
                .toList());
    }

    public List<Food> foods(Recipe r) {
        return List.copyOf(foodsOf(r).values());
    }

    private Map<String, Food> foodsOf(Recipe r) {
        return r.getIngredients().stream().map(RecipeIngredient::getFoodId).filter(Objects::nonNull).distinct()
                .map(id -> library.find(r.getHouseholdId(), id).orElse(null)).filter(Objects::nonNull)
                .collect(Collectors.toMap(Food::id, Function.identity()));
    }

    private void apply(Member me, Recipe r, RecipeInput in) {
        List<RecipeIngredient> next = new ArrayList<>();
        for (IngredientInput i : in.ingredients()) {
            String label = i.label() == null || i.label().isBlank() ? null : i.label().trim();
            if (i.foodId() != null && !i.foodId().isBlank()) {
                Food f = library.find(me.getHousehold().getId(), i.foodId())
                        .orElseThrow(() -> new BadRequestException("Unknown food: " + i.foodId()));
                try {
                    i.unit().toGrams(f, i.quantity());
                } catch (IllegalArgumentException e) {
                    throw new BadRequestException(e.getMessage());
                }
                next.add(new RecipeIngredient(f.id(), i.quantity(), i.unit(), label == null ? f.name() : label));
            } else {
                if (label == null) {
                    throw new BadRequestException("An ingredient needs a food or a text");
                }
                next.add(new RecipeIngredient(null, i.quantity(), i.unit(), label));
            }
        }
        r.update(in.name().trim(), in.mealTypes() == null ? EnumSet.noneOf(app.fitnesscoach.food.nutrition.MealType.class)
                : in.mealTypes(), Boolean.TRUE.equals(in.batchFriendly()), blankToNull(in.steps()),
                blankToNull(in.notes()));
        r.replaceIngredients(next);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private RecipeView view(Recipe r, List<Eater> eaters) {
        RecipeMath.Result math = math(r);
        List<IngredientView> ingredients = new ArrayList<>();
        for (int i = 0; i < r.getIngredients().size(); i++) {
            RecipeIngredient ing = r.getIngredients().get(i);
            RecipeMath.LineResult lr = math.lines().get(i);
            Food f = lr.line().food();
            ingredients.add(new IngredientView(ing.getFoodId(), f == null ? null : f.name(), ing.getLabel(),
                    ing.getQuantity().stripTrailingZeros(), ing.getUnit(), f == null ? null : f.pieceName(),
                    lr.grams(), lr.macros(), lr.problem()));
        }
        List<Food> foods = foods(r);
        String author = eaters.stream().filter(e -> e.memberId().equals(r.getCreatedBy())).map(Eater::name)
                .findFirst().orElse(null);
        return new RecipeView(r.getId(), r.getName(), r.getMealTypes(), r.isBatchFriendly(), r.getSteps(),
                r.getNotes(), r.getSource(), ingredients, math.total().rounded(),
                math.totalGrams().setScale(0, RoundingMode.HALF_UP), math.unresolved(), warnings(foods, eaters),
                RuleChecker.dislikes(foods, eaters).stream()
                        .map(d -> "%s doesn't like %s".formatted(d.memberName(), d.foodName().toLowerCase()))
                        .distinct().toList(),
                author);
    }

    private RecipeSummary summary(Recipe r, List<Eater> eaters) {
        RecipeMath.Result math = math(r);
        Macros total = math.total().rounded();
        BigDecimal density = total.kcal().signum() == 0 ? BigDecimal.ZERO
                : total.protein().multiply(BigDecimal.valueOf(100)).divide(total.kcal(), 1, RoundingMode.HALF_UP);
        return new RecipeSummary(r.getId(), r.getName(), r.getMealTypes(), r.isBatchFriendly(), r.getSource(), total,
                density, warnings(foods(r), eaters), math.unresolved());
    }

    private static List<String> warnings(List<Food> foods, List<Eater> eaters) {
        return RuleChecker.violations(foods, eaters).stream().map(RuleChecker.Violation::message).distinct().toList();
    }
}
