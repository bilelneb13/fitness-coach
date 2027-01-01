package app.fitnesscoach.food;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.fitnesscoach.ApiTestSupport;
import app.fitnesscoach.food.ai.AiRecipe;
import app.fitnesscoach.food.ai.RecipeSuggester;
import com.jayway.jsonpath.JsonPath;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Recipes, rules, the plan, logging, shopping and AI suggestions, through the HTTP API with a real database. */
class FoodApiTest extends ApiTestSupport {

    /** Stands in for Claude: returns whatever the test sets, and records the prompt. */
    static class FakeSuggester implements RecipeSuggester {
        boolean available = true;
        List<AiRecipe> next = List.of();
        String lastPrompt;

        @Override
        public boolean available() {
            return available;
        }

        @Override
        public List<AiRecipe> suggest(String systemPrompt, String userPrompt) {
            lastPrompt = userPrompt;
            return next;
        }
    }

    @TestConfiguration
    static class FakeAi {
        @Bean
        @Primary
        FakeSuggester fakeSuggester() {
            return new FakeSuggester();
        }
    }

    @Autowired
    private FakeSuggester ai;

    private Session bilel;
    private Session partner;
    private Session outsider;

    private static final String MONDAY = "2026-11-02";

    private static final String CHICKEN_RICE = """
            {"name":"Chicken rice","mealTypes":["LUNCH","DINNER"],"batchFriendly":true,"steps":"Cook.",
             "ingredients":[
               {"foodId":"chicken-breast","quantity":600,"unit":"G"},
               {"foodId":"rice-basmati","quantity":300,"unit":"G"},
               {"foodId":"olive-oil","quantity":1,"unit":"TBSP"},
               {"foodId":"onion","quantity":2,"unit":"PIECE"},
               {"foodId":null,"quantity":1,"unit":"TBSP","label":"Fish sauce"}]}""";

    @BeforeEach
    void setUp() throws Exception {
        bilel = register("bilel@example.com", "Bilel", null);
        partner = register("partner@example.com", "Partner", inviteCode(bilel));
        outsider = register("outsider@example.com", "Outsider", null);
        ai.available = true;
        ai.next = List.of();
    }

    // ---- helpers ----

    private ResultActions send(Session s, org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder b,
                               String json) throws Exception {
        return mvc.perform(b.session(s.http()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json == null ? "{}" : json));
    }

    private String body(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString();
    }

    private String createRecipe(Session s, String json) throws Exception {
        return JsonPath.read(body(send(s, post("/api/recipes"), json).andExpect(status().isCreated())), "$.id");
    }

    private void setTargets(Session s, int kcal, int protein, int carbs, int fat) throws Exception {
        send(s, put("/api/food/targets"), "{\"kcal\":%d,\"protein\":%d,\"carbs\":%d,\"fat\":%d}"
                .formatted(kcal, protein, carbs, fat)).andExpect(status().isOk());
    }

    private void setRules(Session s, String rulesJson, String dislikesJson) throws Exception {
        send(s, put("/api/food/profile"), "{\"rules\":%s,\"dislikes\":%s,\"activityLevel\":\"MODERATE\"}"
                .formatted(rulesJson, dislikesJson)).andExpect(status().isOk());
    }

    private String portions(String bilelId, String partnerId, String meal, String... dates) {
        List<String> out = new ArrayList<>();
        for (String d : dates) {
            if (bilelId != null) {
                out.add("{\"memberId\":\"%s\",\"date\":\"%s\",\"meal\":\"%s\"}".formatted(bilelId, d, meal));
            }
            if (partnerId != null) {
                out.add("{\"memberId\":\"%s\",\"date\":\"%s\",\"meal\":\"%s\"}".formatted(partnerId, d, meal));
            }
        }
        return "[" + String.join(",", out) + "]";
    }

    private String batchLunches(Session s, String recipeId) throws Exception {
        String json = "{\"recipeId\":\"%s\",\"mode\":\"BATCH\",\"cookDate\":\"%s\",\"portions\":%s}".formatted(
                recipeId, "2026-11-01", portions(bilel.memberId(), partner.memberId(), "LUNCH",
                        "2026-11-02", "2026-11-03", "2026-11-04", "2026-11-05"));
        return body(send(s, post("/api/food/cooks"), json).andExpect(status().isCreated()));
    }

    // ---- recipes ----

    @Test
    void recipeMacrosAreComputedFromIngredients() throws Exception {
        String id = createRecipe(bilel, CHICKEN_RICE);
        // 600 g chicken 720 kcal + 300 g basmati 1068 + 13.8 g oil 122 + 220 g onion 88
        mvc.perform(get("/api/recipes/" + id).session(partner.http()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total.kcal").value(1998))
                .andExpect(jsonPath("$.total.protein").value(161.4))
                .andExpect(jsonPath("$.ingredients[2].grams").value(13.8))
                .andExpect(jsonPath("$.ingredients[3].grams").value(220.0))
                .andExpect(jsonPath("$.ingredients[4].problem", containsString("Not matched")))
                .andExpect(jsonPath("$.unresolved").value(1))
                .andExpect(jsonPath("$.createdBy").value("Bilel"));
        mvc.perform(get("/api/recipes/" + id).session(outsider.http())).andExpect(status().isNotFound());
        mvc.perform(get("/api/recipes").session(outsider.http())).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void pastedIngredientsArePreviewed() throws Exception {
        send(bilel, post("/api/recipes/parse"), "{\"text\":\"500 g chicken breast\\n2 tbsp olive oil\\n3 eggs\\n"
                + "1 pinch of stardust\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lines", hasSize(4)))
                .andExpect(jsonPath("$.lines[2].foodId").value("egg"))
                .andExpect(jsonPath("$.lines[2].unit").value("PIECE"))
                .andExpect(jsonPath("$.lines[3].foodId").value(nullValue()))
                .andExpect(jsonPath("$.total.kcal").value(600 + 244 + 236)); // 27.6 g of oil = 244 kcal, 165 g of eggs = 236 kcal
    }

    @Test
    void customFoodsStayInTheirHousehold() throws Exception {
        String food = body(send(bilel, post("/api/foods"), """
                {"name":"Protein pudding","category":"DAIRY_EGGS","kcal":80,"protein":10,"carbs":6,"fat":1.5,
                 "tags":["LACTOSE"],"gramsPerPiece":200,"pieceName":"pot"}""").andExpect(status().isCreated()));
        String id = JsonPath.read(food, "$.id");
        mvc.perform(get("/api/foods?q=pudding").session(partner.http())).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(get("/api/foods?q=pudding").session(outsider.http())).andExpect(jsonPath("$", hasSize(0)));
        send(outsider, post("/api/recipes"), "{\"name\":\"x\",\"ingredients\":[{\"foodId\":\"%s\",\"quantity\":1,"
                .formatted(id) + "\"unit\":\"PIECE\"}]}").andExpect(status().isBadRequest());
        // Calories that don't match the macros are refused: usually per-serving values typed as per-100 g
        send(bilel, post("/api/foods"), """
                {"name":"Bad label","category":"OTHER","kcal":500,"protein":10,"carbs":6,"fat":1.5}""")
                .andExpect(status().isBadRequest());
    }

    // ---- rules ----

    @Test
    void eitherPersonsHardRuleBlocksPlanningTheirPortion() throws Exception {
        setRules(partner, "[\"HALAL\"]", "[\"mushroom\"]");
        String bacon = createRecipe(bilel, """
                {"name":"Bacon pasta","ingredients":[{"foodId":"bacon","quantity":200,"unit":"G"},
                 {"foodId":"pasta","quantity":300,"unit":"G"},{"foodId":"mushrooms","quantity":200,"unit":"G"}]}""");
        mvc.perform(get("/api/recipes/" + bacon).session(bilel.http()))
                .andExpect(jsonPath("$.ruleWarnings[0]").value("Bacon (pork) breaks Partner's rule: halal"))
                .andExpect(jsonPath("$.dislikeNotes[0]").value("Partner doesn't like mushrooms"));

        String both = "{\"recipeId\":\"%s\",\"mode\":\"TONIGHT\",\"cookDate\":\"%s\",\"portions\":%s}".formatted(bacon,
                MONDAY, portions(bilel.memberId(), partner.memberId(), "DINNER", MONDAY));
        send(bilel, post("/api/food/cooks/preview"), both).andExpect(status().isOk())
                .andExpect(jsonPath("$.blockers[0]", containsString("halal")));
        send(bilel, post("/api/food/cooks"), both).andExpect(status().isBadRequest());

        String justMe = "{\"recipeId\":\"%s\",\"mode\":\"TONIGHT\",\"cookDate\":\"%s\",\"portions\":%s}".formatted(
                bacon, MONDAY, portions(bilel.memberId(), null, "DINNER", MONDAY));
        send(bilel, post("/api/food/cooks"), justMe).andExpect(status().isCreated());
    }

    // ---- plan ----

    @Test
    void batchLunchesAreSplitByEachPersonsTargets() throws Exception {
        setTargets(bilel, 2740, 144, 370, 76);
        setTargets(partner, 1770, 130, 202, 49);
        String recipe = createRecipe(bilel, CHICKEN_RICE);
        String cook = batchLunches(partner, recipe);
        // Lunch budgets 959 and 619.5 kcal, 4 days: 6314 kcal from a 1998 kcal recipe -> cook 3.25x
        org.assertj.core.api.Assertions.assertThat(JsonPath.<Double>read(cook, "$.scale")).isEqualTo(3.25);
        org.assertj.core.api.Assertions.assertThat(JsonPath.<List<Double>>read(cook,
                "$.portions[?(@.memberName=='Bilel')].share")).containsOnly(0.147);
        org.assertj.core.api.Assertions.assertThat(JsonPath.<List<Double>>read(cook,
                "$.portions[?(@.memberName=='Partner')].share")).containsOnly(0.095);

        mvc.perform(get("/api/food/week?date=2026-11-04").session(bilel.http()))
                .andExpect(jsonPath("$.start").value(MONDAY))
                .andExpect(jsonPath("$.cooks", hasSize(1))) // cooked on Sunday, belongs to the week it feeds
                .andExpect(jsonPath("$.portions", hasSize(8)))
                .andExpect(jsonPath("$.members", hasSize(2)));
        mvc.perform(get("/api/food/week?date=2026-11-04").session(outsider.http()))
                .andExpect(jsonPath("$.portions", hasSize(0)));
        mvc.perform(get("/api/food/week?date=2026-10-27").session(bilel.http()))
                .andExpect(jsonPath("$.cooks", hasSize(0)));
        // ...and on that week's shopping list
        mvc.perform(get("/api/shopping?week=" + MONDAY).session(partner.http()))
                .andExpect(jsonPath("$.cooks").value(1));
        mvc.perform(get("/api/shopping?week=2026-10-27").session(partner.http()))
                .andExpect(jsonPath("$.cooks").value(0));

        // A second plan for the same person and meal is refused
        send(bilel, post("/api/food/cooks"), "{\"recipeId\":\"%s\",\"mode\":\"TONIGHT\",\"cookDate\":\"%s\",\"portions\":%s}"
                .formatted(recipe, MONDAY, portions(bilel.memberId(), null, "LUNCH", MONDAY)))
                .andExpect(status().isConflict());
        // A planned recipe can't be deleted
        send(bilel, delete("/api/recipes/" + recipe), null).andExpect(status().isConflict());
        String cookId = JsonPath.read(cook, "$.id");
        send(outsider, delete("/api/food/cooks/" + cookId), null).andExpect(status().isNotFound());
        send(bilel, delete("/api/food/cooks/" + cookId), null).andExpect(status().isNoContent());
        send(bilel, delete("/api/recipes/" + recipe), null).andExpect(status().isNoContent());
    }

    @Test
    void thePlanIsTheLogAndOnlyChangesAreDeclared() throws Exception {
        setTargets(bilel, 2740, 144, 370, 76);
        setTargets(partner, 1770, 130, 202, 49);
        String cook = batchLunches(bilel, createRecipe(bilel, CHICKEN_RICE));
        String portion = JsonPath.<List<String>>read(cook,
                "$.portions[?(@.memberName=='Bilel' && @.date=='2026-11-02')].id").getFirst();

        // Planned portion counts as eaten: 6493.5 kcal pot x 14.7% = 955 kcal, 77 g protein. 67 g short: 2 scoops.
        mvc.perform(get("/api/food/day/" + MONDAY).session(bilel.http()))
                .andExpect(jsonPath("$.countsAsEaten").value(true))
                .andExpect(jsonPath("$.portions", hasSize(1)))
                .andExpect(jsonPath("$.total.kcal").value(955))
                .andExpect(jsonPath("$.remaining.kcal").value(2740 - 955))
                .andExpect(jsonPath("$.whey.scoops").value(2))
                .andExpect(jsonPath("$.onPlan").value(true));

        send(bilel, put("/api/food/portions/" + portion), "{\"status\":\"MORE\"}")
                .andExpect(jsonPath("$.counted.kcal").value(1193));
        send(bilel, post("/api/food/day/" + MONDAY + "/whey"), null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.kind").value("WHEY"));
        mvc.perform(get("/api/food/day/" + MONDAY).session(bilel.http()))
                .andExpect(jsonPath("$.extras", hasSize(1)))
                .andExpect(jsonPath("$.whey").value(nullValue()));

        // Ate out instead, with a rough preset estimate; the partner can log it on Bilel's behalf
        send(partner, put("/api/food/portions/" + portion),
                "{\"status\":\"ATE_OUT\",\"replacement\":{\"preset\":\"BURGER_AND_FRIES\",\"size\":\"BIG\"}}")
                .andExpect(jsonPath("$.counted.kcal").value(1430))
                .andExpect(jsonPath("$.replacementLabel").value("Burger and fries (big)"));
        send(bilel, put("/api/food/portions/" + portion), "{\"status\":\"SWAPPED\"}")
                .andExpect(status().isBadRequest());
        send(outsider, put("/api/food/portions/" + portion), "{\"status\":\"SKIPPED\"}")
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/food/day/" + MONDAY).session(bilel.http()))
                .andExpect(jsonPath("$.onPlan").value(false));

        // Extras are private: only their owner can delete them
        String extra = JsonPath.read(body(send(bilel, post("/api/food/extras"),
                "{\"date\":\"%s\",\"meal\":\"SNACK\",\"foodId\":\"banana\",\"quantity\":1,\"unit\":\"PIECE\"}"
                        .formatted(MONDAY)).andExpect(status().isCreated())), "$.id");
        send(partner, delete("/api/food/extras/" + extra), null).andExpect(status().isNotFound());
        send(bilel, delete("/api/food/extras/" + extra), null).andExpect(status().isNoContent());
        // The partner's day shows only the partner's portion
        mvc.perform(get("/api/food/day/" + MONDAY).session(partner.http()))
                .andExpect(jsonPath("$.portions", hasSize(1)))
                .andExpect(jsonPath("$.portions[0].memberName").value("Partner"))
                .andExpect(jsonPath("$.extras", hasSize(0)));
    }

    @Test
    void tonightSplitsDinnerAndATomorrowLunchBox() throws Exception {
        String recipe = createRecipe(bilel, CHICKEN_RICE);
        String json = "{\"recipeId\":\"%s\",\"mode\":\"TONIGHT\",\"cookDate\":\"2026-11-06\",\"scale\":1,\"portions\":[%s,%s,%s]}"
                .formatted(recipe,
                        "{\"memberId\":\"%s\",\"date\":\"2026-11-06\",\"meal\":\"DINNER\"}".formatted(bilel.memberId()),
                        "{\"memberId\":\"%s\",\"date\":\"2026-11-06\",\"meal\":\"DINNER\"}".formatted(partner.memberId()),
                        "{\"memberId\":\"%s\",\"date\":\"2026-11-07\",\"meal\":\"LUNCH\"}".formatted(partner.memberId()));
        // No targets yet: defaults are used and said so
        send(bilel, post("/api/food/cooks/preview"), json).andExpect(status().isOk())
                .andExpect(jsonPath("$.scale").value(1))
                .andExpect(jsonPath("$.portions", hasSize(3)))
                .andExpect(jsonPath("$.notes[0]", containsString("no calorie target")));
        String cook = body(send(bilel, post("/api/food/cooks"), json).andExpect(status().isCreated()));
        String cookId = JsonPath.read(cook, "$.id");
        send(bilel, put("/api/food/cooks/" + cookId + "/units"), "{\"totalUnits\":10,\"unitName\":\"ladles\"}")
                .andExpect(jsonPath("$.portions[0].units").isNumber())
                .andExpect(jsonPath("$.portions[0].unitName").value("ladles"));
    }

    // ---- shopping ----

    @Test
    void shoppingListAddsUpTheWeek() throws Exception {
        setRules(partner, "[\"HALAL\"]", "[]");
        String recipe = createRecipe(bilel, CHICKEN_RICE);
        String json = "{\"recipeId\":\"%s\",\"mode\":\"BATCH\",\"cookDate\":\"%s\",\"scale\":2,\"portions\":%s}".formatted(
                recipe, MONDAY, portions(bilel.memberId(), partner.memberId(), "LUNCH", MONDAY, "2026-11-03"));
        send(bilel, post("/api/food/cooks"), json).andExpect(status().isCreated());

        String list = body(mvc.perform(get("/api/shopping?week=2026-11-05").session(partner.http()))
                .andExpect(status().isOk()));
        org.assertj.core.api.Assertions.assertThat(JsonPath.<List<String>>read(list,
                "$.items[?(@.key=='chicken-breast')].amount")).containsExactly("1.2 kg");
        org.assertj.core.api.Assertions.assertThat(JsonPath.<List<String>>read(list,
                "$.items[?(@.key=='chicken-breast')].note")).containsExactly("halal");
        org.assertj.core.api.Assertions.assertThat(JsonPath.<List<String>>read(list,
                "$.items[?(@.key=='onion')].amount")).containsExactly("4 onions");
        org.assertj.core.api.Assertions.assertThat(JsonPath.<List<String>>read(list,
                "$.items[?(@.key=='text:fish sauce')].amount")).containsExactly("see recipe");

        send(partner, put("/api/shopping/checks"), "{\"week\":\"%s\",\"key\":\"onion\",\"checked\":true}".formatted(MONDAY))
                .andExpect(status().isNoContent());
        String extra = JsonPath.read(body(send(bilel, post("/api/shopping/extras"),
                "{\"week\":\"%s\",\"label\":\"Coffee\"}".formatted(MONDAY)).andExpect(status().isCreated())), "$.id");
        String after = body(mvc.perform(get("/api/shopping?week=" + MONDAY).session(bilel.http())));
        org.assertj.core.api.Assertions.assertThat(JsonPath.<List<Boolean>>read(after,
                "$.items[?(@.key=='onion')].checked")).containsExactly(true);
        org.assertj.core.api.Assertions.assertThat(JsonPath.<List<String>>read(after, "$.extras[*].label"))
                .containsExactly("Coffee");
        send(outsider, put("/api/shopping/extras/" + extra), "{\"checked\":true}").andExpect(status().isNotFound());
        mvc.perform(get("/api/shopping?week=" + MONDAY).session(outsider.http()))
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    // ---- targets ----

    @Test
    void targetsAreCalculatedThenAcceptedWithOneTap() throws Exception {
        mvc.perform(get("/api/food/profile").session(partner.http()))
                .andExpect(jsonPath("$.suggestion").value(nullValue()))
                .andExpect(jsonPath("$.suggestionMissing", containsString("sex, birth year and height")));
        send(partner, put("/api/profile"), """
                {"displayName":"Partner","goal":"FAT_LOSS","sex":"FEMALE","birthYear":%d,"heightCm":165,
                 "timezone":"Europe/Paris","coachTone":"SUPPORTIVE","sharing":{"weight":false,"measurements":false}}"""
                .formatted(java.time.Year.now().getValue() - 30)) // the targets below are for a 30-year-old
                .andExpect(status().isOk());
        logBody(partner, java.time.LocalDate.now().toString(), "{\"weightKg\":65}");
        mvc.perform(get("/api/food/profile").session(partner.http()))
                .andExpect(jsonPath("$.targets.kcal").value(nullValue()))
                .andExpect(jsonPath("$.suggestion.targets.kcal").value(1770))
                .andExpect(jsonPath("$.suggestion.targets.protein").value(130));
        send(partner, post("/api/food/targets/accept-suggested"), null)
                .andExpect(jsonPath("$.targets.kcal").value(1770));
    }

    // ---- AI ----

    @Test
    void aiSuggestionsAreCheckedAndComputedInJava() throws Exception {
        setRules(partner, "[\"HALAL\"]", "[]");
        createRecipe(bilel, CHICKEN_RICE);
        ai.next = List.of(
                new AiRecipe("Chicken broccoli rice", "High protein, keeps well", true, List.of(
                        new AiRecipe.Ingredient("chicken-breast", 500),
                        new AiRecipe.Ingredient("rice-basmati", 250),
                        new AiRecipe.Ingredient("broccoli", 300)), List.of("Cook rice", "Stir-fry")),
                new AiRecipe("Carbonara", "Classic", false, List.of(
                        new AiRecipe.Ingredient("bacon", 150), new AiRecipe.Ingredient("pasta", 300)), List.of()),
                new AiRecipe("Dragon bowl", "Exotic", false, List.of(
                        new AiRecipe.Ingredient("dragon-fruit", 200)), List.of()));

        String result = body(send(bilel, post("/api/recipes/suggest"), "{\"meal\":\"LUNCH\",\"days\":3}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suggestions", hasSize(1)))
                .andExpect(jsonPath("$.dropped").value(2))
                // 500 g chicken 600 kcal + 250 g basmati 890 + 300 g broccoli 102
                .andExpect(jsonPath("$.suggestions[0].total.kcal").value(1592)));
        org.assertj.core.api.Assertions.assertThat(ai.lastPrompt)
                .contains("chicken-breast | Chicken breast")
                .doesNotContain("bacon |")
                .contains("Chicken rice")
                .contains("3 days of lunch boxes");
        org.assertj.core.api.Assertions.assertThat(JsonPath.<String>read(result, "$.suggestions[0].name"))
                .isEqualTo("Chicken broccoli rice");

        ai.available = false;
        send(bilel, post("/api/recipes/suggest"), "{}").andExpect(status().isServiceUnavailable());
    }
}
