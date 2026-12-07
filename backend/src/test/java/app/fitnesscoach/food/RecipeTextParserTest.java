package app.fitnesscoach.food;

import static org.assertj.core.api.Assertions.assertThat;

import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodCatalog;
import app.fitnesscoach.food.catalog.FoodNames.Confidence;
import app.fitnesscoach.food.catalog.Unit;
import app.fitnesscoach.food.recipe.RecipeTextParser;
import app.fitnesscoach.food.recipe.RecipeTextParser.ParsedLine;
import java.util.List;
import org.junit.jupiter.api.Test;

class RecipeTextParserTest {

    private static final List<Food> LIBRARY = List.copyOf(FoodCatalog.all());

    private static ParsedLine one(String line) {
        List<ParsedLine> parsed = RecipeTextParser.parse(line, LIBRARY);
        assertThat(parsed).hasSize(1);
        return parsed.getFirst();
    }

    private static void expect(String line, String quantity, Unit unit, String foodId) {
        ParsedLine p = one(line);
        assertThat(p.food()).as(line).isNotNull();
        assertThat(p.food().id()).as(line).isEqualTo(foodId);
        assertThat(p.quantity()).as(line).isEqualByComparingTo(quantity);
        assertThat(p.unit()).as(line).isEqualTo(unit);
        assertThat(p.problem()).as(line).isNull();
    }

    @Test
    void readsCommonLines() {
        expect("500 g chicken breast", "500", Unit.G, "chicken-breast");
        expect("500g chicken breasts", "500", Unit.G, "chicken-breast");
        expect("2 tbsp olive oil", "2", Unit.TBSP, "olive-oil");
        expect("3 eggs", "3", Unit.PIECE, "egg");
        expect("1/2 onion", "0.5", Unit.PIECE, "onion");
        expect("½ onion", "0.5", Unit.PIECE, "onion");
        expect("1 can chopped tomatoes", "1", Unit.PIECE, "tomato-canned");
        expect("250 ml milk", "250", Unit.ML, "milk-semi");
        expect("1.5 kg potatoes", "1.5", Unit.KG, "potato");
        expect("1 scoop whey", "1", Unit.PIECE, "whey-protein");
        expect("- 300 g basmati rice", "300", Unit.G, "rice-basmati");
        expect("Chicken breast 500 g", "500", Unit.G, "chicken-breast");
        expect("20 cl light cream", "200", Unit.ML, "cooking-cream-light");
    }

    @Test
    void readsFrenchLines() {
        expect("200g de riz", "200", Unit.G, "rice-white");
        expect("1 c.à.s huile d'olive", "1", Unit.TBSP, "olive-oil");
        expect("2 gousses d'ail", "2", Unit.PIECE, "garlic");
    }

    @Test
    void spicesNeedNoQuantity() {
        ParsedLine p = one("salt to taste");
        assertThat(p.food().id()).isEqualTo("salt");
        assertThat(p.problem()).isNull();
    }

    @Test
    void flagsWhatItCannotRead() {
        ParsedLine unknown = one("2 tbsp unicorn dust");
        assertThat(unknown.food()).isNull();
        assertThat(unknown.confidence()).isEqualTo(Confidence.NONE);
        assertThat(unknown.problem()).contains("No match");

        assertThat(one("chicken breast").problem()).isEqualTo("Add a quantity");
        assertThat(one("2 slices olive oil").problem()).contains("not counted in pieces");
    }

    @Test
    void skipsBlankLinesAndHeadings() {
        assertThat(RecipeTextParser.parse("Ingredients:\n\n500 g chicken breast\n  \n2 onions", LIBRARY)).hasSize(2);
    }
}
