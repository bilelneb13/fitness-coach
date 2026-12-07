package app.fitnesscoach.food;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodCatalog;
import app.fitnesscoach.food.catalog.FoodNames;
import app.fitnesscoach.food.catalog.FoodTag;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Guards the hand-entered food table against typos. */
class FoodCatalogTest {

    private static final List<Food> ALL = List.copyOf(FoodCatalog.all());

    @Test
    void caloriesMatchTheMacros() {
        for (Food f : ALL) {
            if (f.kcal().signum() == 0 || f.tags().contains(FoodTag.ALCOHOL)) {
                continue;
            }
            BigDecimal fromMacros = f.protein().add(f.carbs()).multiply(BigDecimal.valueOf(4))
                    .add(f.fat().multiply(BigDecimal.valueOf(9)));
            BigDecimal tolerance = f.kcal().multiply(new BigDecimal("0.15")).max(BigDecimal.valueOf(25));
            assertThat(fromMacros.subtract(f.kcal()).abs()).as(f.name()).isLessThanOrEqualTo(tolerance);
            assertThat(f.protein().add(f.carbs()).add(f.fat())).as(f.name()).isLessThanOrEqualTo(BigDecimal.valueOf(100));
        }
    }

    @Test
    void everyNameAndAliasFindsItsOwnFood() {
        List<String> wrong = new java.util.ArrayList<>();
        for (Food f : ALL) {
            for (String typed : java.util.stream.Stream.concat(java.util.stream.Stream.of(f.name()),
                    f.aliases().stream()).toList()) {
                Food found = FoodNames.match(typed, ALL).food();
                if (found == null || !found.id().equals(f.id())) {
                    wrong.add(typed + " -> " + (found == null ? "nothing" : found.id()) + " (want " + f.id() + ")");
                }
            }
        }
        assertThat(wrong).isEmpty();
    }

    @Test
    void porkIsAlsoMeat() {
        ALL.stream().filter(f -> f.tags().contains(FoodTag.PORK))
                .forEach(f -> assertThat(f.tags()).as(f.name()).contains(FoodTag.MEAT));
    }
}
