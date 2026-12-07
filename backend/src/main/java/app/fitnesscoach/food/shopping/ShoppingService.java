package app.fitnesscoach.food.shopping;

import app.fitnesscoach.common.NotFoundException;
import app.fitnesscoach.food.FoodMembers;
import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodLibrary;
import app.fitnesscoach.food.plan.Cook;
import app.fitnesscoach.food.plan.CookRepository;
import app.fitnesscoach.food.recipe.Recipe;
import app.fitnesscoach.food.recipe.RecipeIngredient;
import app.fitnesscoach.food.recipe.RecipeRepository;
import app.fitnesscoach.food.rules.FoodRule;
import app.fitnesscoach.member.Member;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The household's shopping list for a week, built from the pots that feed that week, plus lines added by hand. */
@Service
public class ShoppingService {

    private final CookRepository cooks;
    private final RecipeRepository recipes;
    private final FoodLibrary library;
    private final FoodMembers members;
    private final ShoppingCheckRepository checks;
    private final ShoppingExtraRepository extras;

    ShoppingService(CookRepository cooks, RecipeRepository recipes, FoodLibrary library, FoodMembers members,
                    ShoppingCheckRepository checks, ShoppingExtraRepository extras) {
        this.cooks = cooks;
        this.recipes = recipes;
        this.library = library;
        this.members = members;
        this.checks = checks;
        this.extras = extras;
    }

    public record ItemView(String key, String name, String category, String amount, List<String> recipes,
                           String note, boolean checked) {
    }

    public record ExtraView(UUID id, String label, boolean checked) {
    }

    public record ListView(LocalDate weekStart, List<ItemView> items, List<ExtraView> extras, int cooks) {
    }

    @Transactional(readOnly = true)
    public ListView get(UUID memberId, LocalDate anyDay) {
        Member me = members.get(memberId);
        UUID household = me.getHousehold().getId();
        LocalDate start = anyDay.with(DayOfWeek.MONDAY);
        LocalDate end = start.plusDays(6);
        // Pots belong to the week they feed (a Sunday batch for the week ahead is on that week's list).
        List<Cook> weekCooks = cooks.findByHouseholdIdAndCookDateBetweenOrderByCookDate(household, start.minusDays(6),
                end).stream().filter(c -> !c.firstMealDate().isBefore(start) && !c.firstMealDate().isAfter(end))
                .toList();
        List<ShoppingList.Need> needs = new ArrayList<>();
        for (Cook c : weekCooks) {
            Recipe r = recipes.findById(c.getRecipeId()).orElse(null);
            if (r == null) {
                continue;
            }
            for (RecipeIngredient i : r.getIngredients()) {
                Food f = library.find(household, i.getFoodId()).orElse(null);
                needs.add(new ShoppingList.Need(f, i.getLabel(), i.getQuantity().multiply(c.getScale()), i.getUnit(),
                        r.getName()));
            }
        }
        boolean halal = members.profiles(members.household(me)).values().stream()
                .anyMatch(p -> p.getRules().contains(FoodRule.HALAL));
        Set<String> ticked = checks.findByHouseholdIdAndWeekStart(household, start).stream()
                .map(ShoppingCheck::getItemKey).collect(Collectors.toSet());
        List<ItemView> items = ShoppingList.build(needs, halal).stream()
                .map(i -> new ItemView(i.key(), i.name(), i.category().name(), i.amount(), i.recipes(), i.note(),
                        ticked.contains(i.key())))
                .toList();
        List<ExtraView> extraViews = extras.findByHouseholdIdAndWeekStartOrderByCreatedAt(household, start).stream()
                .map(e -> new ExtraView(e.getId(), e.getLabel(), e.isChecked())).toList();
        return new ListView(start, items, extraViews, weekCooks.size());
    }

    @Transactional
    public void check(UUID memberId, LocalDate anyDay, String key, boolean checked) {
        Member me = members.get(memberId);
        UUID household = me.getHousehold().getId();
        LocalDate start = anyDay.with(DayOfWeek.MONDAY);
        var existing = checks.findByHouseholdIdAndWeekStartAndItemKey(household, start, key);
        if (checked && existing.isEmpty()) {
            checks.save(new ShoppingCheck(household, start, key));
        } else if (!checked) {
            existing.ifPresent(checks::delete);
        }
    }

    @Transactional
    public ExtraView addExtra(UUID memberId, LocalDate anyDay, String label) {
        Member me = members.get(memberId);
        ShoppingExtra e = extras.save(new ShoppingExtra(me.getHousehold().getId(), anyDay.with(DayOfWeek.MONDAY),
                label.trim()));
        return new ExtraView(e.getId(), e.getLabel(), e.isChecked());
    }

    @Transactional
    public ExtraView setExtraChecked(UUID memberId, UUID extraId, boolean checked) {
        ShoppingExtra e = loadExtra(memberId, extraId);
        e.setChecked(checked);
        return new ExtraView(e.getId(), e.getLabel(), e.isChecked());
    }

    @Transactional
    public void deleteExtra(UUID memberId, UUID extraId) {
        extras.delete(loadExtra(memberId, extraId));
    }

    private ShoppingExtra loadExtra(UUID memberId, UUID extraId) {
        Member me = members.get(memberId);
        return extras.findById(extraId).filter(e -> e.getHouseholdId().equals(me.getHousehold().getId()))
                .orElseThrow(() -> new NotFoundException("Item not found"));
    }
}
