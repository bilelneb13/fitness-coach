package app.fitnesscoach.food;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodCatalog;
import app.fitnesscoach.food.catalog.Unit;
import app.fitnesscoach.food.shopping.ShoppingList;
import app.fitnesscoach.food.shopping.ShoppingList.Item;
import app.fitnesscoach.food.shopping.ShoppingList.Need;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ShoppingListTest {

    private static Need need(String foodId, String qty, Unit unit, String recipe) {
        Food f = FoodCatalog.byId(foodId).orElseThrow();
        return new Need(f, f.name(), new BigDecimal(qty), unit, recipe);
    }

    @Test
    void addsUpTheWeeksPots() {
        List<Item> items = ShoppingList.build(List.of(
                need("egg", "3", Unit.PIECE, "Shakshuka"),
                need("egg", "1.5", Unit.PIECE, "Fried rice"),
                need("rice-basmati", "150", Unit.G, "Fried rice"),
                need("rice-basmati", "187.5", Unit.G, "Chicken curry"),
                need("chicken-breast", "1200", Unit.G, "Chicken curry"),
                need("salt", "0", Unit.G, "Chicken curry"),
                new Need(null, "Fish sauce", BigDecimal.ONE, Unit.TBSP, "Fried rice")), true);

        Map<String, Item> byKey = items.stream().collect(Collectors.toMap(Item::key, Function.identity()));
        assertThat(byKey.get("egg").amount()).isEqualTo("5 eggs");
        assertThat(byKey.get("egg").recipes()).containsExactly("Shakshuka", "Fried rice");
        assertThat(byKey.get("rice-basmati").amount()).isEqualTo("340 g");
        assertThat(byKey.get("chicken-breast").amount()).isEqualTo("1.2 kg");
        assertThat(byKey.get("chicken-breast").note()).isEqualTo("halal");
        assertThat(byKey.get("salt").note()).isEqualTo("check the cupboard");
        assertThat(byKey.get("text:fish sauce").amount()).isEqualTo("see recipe");
        // Sorted by shop aisle: produce and meat before the pantry, unmatched lines last.
        assertThat(items.getLast().name()).isEqualTo("Fish sauce");
    }

    @Test
    void noHalalNoteWhenNobodyNeedsIt() {
        List<Item> items = ShoppingList.build(List.of(need("lamb", "500", Unit.G, "Tagine")), false);
        assertThat(items.getFirst().note()).isNull();
    }
}
