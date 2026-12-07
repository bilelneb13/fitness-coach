package app.fitnesscoach.food;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodCatalog;
import app.fitnesscoach.food.rules.FoodRule;
import app.fitnesscoach.food.rules.RuleChecker;
import app.fitnesscoach.food.rules.RuleChecker.Eater;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RuleCheckerTest {

    private static Food food(String id) {
        return FoodCatalog.byId(id).orElseThrow();
    }

    private final Eater bilel = new Eater(UUID.randomUUID(), "Bilel", Set.of(FoodRule.HALAL), List.of("mushroom"));
    private final Eater partner = new Eater(UUID.randomUUID(), "Sara", Set.of(FoodRule.NUT_ALLERGY), List.of());

    @Test
    void eitherPersonsHardRuleAppliesToASharedRecipe() {
        var v = RuleChecker.violations(List.of(food("bacon"), food("pesto"), food("chicken-breast")),
                List.of(bilel, partner));
        assertThat(v).extracting(RuleChecker.Violation::message).containsExactlyInAnyOrder(
                "Bacon (pork) breaks Bilel's rule: halal",
                "Pesto (nuts) breaks Sara's rule: nut allergy");
    }

    @Test
    void halalForbidsAlcoholToo() {
        assertThat(RuleChecker.violations(List.of(food("white-wine")), List.of(bilel))).hasSize(1);
        assertThat(RuleChecker.allowed(food("chicken-breast"), Set.of(FoodRule.HALAL))).isTrue();
        assertThat(RuleChecker.allowed(food("chicken-breast"), Set.of(FoodRule.VEGETARIAN))).isFalse();
    }

    @Test
    void dislikesAreSoftAndMatchWords() {
        var d = RuleChecker.dislikes(List.of(food("mushrooms"), food("onion")), List.of(bilel, partner));
        assertThat(d).singleElement().satisfies(x -> {
            assertThat(x.memberName()).isEqualTo("Bilel");
            assertThat(x.foodName()).isEqualTo("Mushrooms");
        });
        assertThat(RuleChecker.violations(List.of(food("mushrooms")), List.of(bilel))).isEmpty();
    }
}
