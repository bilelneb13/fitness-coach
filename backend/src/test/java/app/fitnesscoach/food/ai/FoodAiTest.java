package app.fitnesscoach.food.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import app.fitnesscoach.food.catalog.Food;
import app.fitnesscoach.food.catalog.FoodCatalog;
import java.net.InetAddress;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;

class FoodAiTest {

    private static final List<Food> FOODS = List.copyOf(FoodCatalog.all());

    @Test
    void estimateIsComputedInJavaFromFoodsAndDishes() {
        var meal = new AiMeal("Chicken and pizza", List.of(
                new AiMeal.Item("chicken-breast", 200, null, 0),
                new AiMeal.Item(null, 0, "PIZZA", 0.6),
                new AiMeal.Item("not-a-food", 100, null, 0)), "Hard to see the oil");
        var view = MealEstimateService.compute(meal, FOODS);
        assertThat(view.lines()).hasSize(2);
        assertThat(view.lines().get(0).amount()).isEqualTo("200 g");
        assertThat(view.lines().get(1).amount()).isEqualTo("0.5 portions"); // rounded to a quarter
        // pizza 1000 kcal per whole -> 500
        assertThat(view.lines().get(1).macros().kcal().intValue()).isEqualTo(500);
        assertThat(view.total().kcal()).isEqualByComparingTo(
                view.lines().get(0).macros().kcal().add(view.lines().get(1).macros().kcal()));
        assertThat(view.doubt()).isEqualTo("Hard to see the oil");
    }

    @Test
    void estimateCapsSillyAmounts() {
        var meal = new AiMeal("Feast", List.of(new AiMeal.Item("chicken-breast", 9000, null, 0),
                new AiMeal.Item(null, 0, "PIZZA", 7)), "");
        var view = MealEstimateService.compute(meal, FOODS);
        assertThat(view.lines().get(0).amount()).isEqualTo("2000 g");
        assertThat(view.lines().get(1).amount()).isEqualTo("3 portions");
        assertThat(view.doubt()).isNull();
    }

    @Test
    void emptyEstimateIsRejected() {
        assertThatThrownBy(() -> MealEstimateService.compute(new AiMeal("x", List.of(), null), FOODS))
                .hasMessageContaining("Couldn't make out the meal");
    }

    @Test
    void readsJsonLdRecipesInTheirCommonShapes() {
        String html = """
                <html><head>
                <script type="application/ld+json">{"@type":"WebSite","name":"Site"}</script>
                <script type="application/ld+json">
                {"@context":"https://schema.org","@graph":[{"@type":"WebPage"},
                 {"@type":["Recipe","NewsArticle"],"name":"Chili &amp; rice",
                  "recipeIngredient":["500 g beef mince","2 onions","1 tin <b>kidney beans</b>"],
                  "recipeYield":["4","4 servings"],
                  "recipeInstructions":[{"@type":"HowToSection","name":"Cook","itemListElement":[
                     {"@type":"HowToStep","text":"Brown the beef."},{"@type":"HowToStep","text":"Add the rest."}]}]}]}
                </script></head><body>Hi</body></html>
                """;
        var found = RecipeHtml.fromJsonLd(html).orElseThrow();
        assertThat(found.name()).isEqualTo("Chili & rice");
        assertThat(found.ingredients()).containsExactly("500 g beef mince", "2 onions", "1 tin kidney beans");
        assertThat(found.steps()).containsExactly("Brown the beef.", "Add the rest.");
        assertThat(found.servings()).isEqualTo("4");
    }

    @Test
    void noRecipeDataMeansAiFallback() {
        assertThat(RecipeHtml.fromJsonLd("<html><script type='application/ld+json'>{broken</script></html>"))
                .isEmpty();
        assertThat(RecipeHtml.visibleText("<html><style>p{}</style><script>x()</script><p>Mix&nbsp;well</p></html>")
                .strip()).isEqualTo("Mix well");
    }

    @Test
    void onlyPublicAddressesAreFetched() throws Exception {
        assertThat(RecipeImportService.isPublic(InetAddress.getByName("93.184.216.34"))).isTrue();
        for (String a : List.of("127.0.0.1", "10.1.2.3", "192.168.1.10", "172.16.0.1", "169.254.169.254",
                "100.64.0.1", "0.0.0.0", "::1", "fd00::1", "fe80::1")) {
            assertThat(RecipeImportService.isPublic(InetAddress.getByName(a))).as(a).isFalse();
        }
        assertThatThrownBy(() -> RecipeImportService.requirePublic(URI.create("file:///etc/passwd")))
                .hasMessageContaining("http");
        assertThatThrownBy(() -> RecipeImportService.requirePublic(URI.create("http://127.0.0.1/")))
                .hasMessageContaining("public");
        assertThatThrownBy(() -> RecipeImportService.requirePublic(URI.create("https://example.com:8443/")))
                .hasMessageContaining("ports");
    }
}
