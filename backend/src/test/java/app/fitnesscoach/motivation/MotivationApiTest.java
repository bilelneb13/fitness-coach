package app.fitnesscoach.motivation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.fitnesscoach.ApiTestSupport;
import app.fitnesscoach.food.ai.AiMeal;
import app.fitnesscoach.food.ai.AiRecipePage;
import app.fitnesscoach.food.ai.FoodReader;
import app.fitnesscoach.food.ai.RecipeImportService;
import app.fitnesscoach.push.EcKeys;
import app.fitnesscoach.push.NotificationService;
import app.fitnesscoach.push.PushSender;
import app.fitnesscoach.push.PushSubscription;
import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.security.interfaces.ECPublicKey;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Notifications, life events, the couple dashboard and the food AI, through the HTTP API with a real database. */
class MotivationApiTest extends ApiTestSupport {

    static class FakeSender implements PushSender {
        final List<String> sent = new ArrayList<>();
        Result next = Result.DELIVERED;

        @Override
        public Result send(PushSubscription subscription, String json) {
            sent.add(json);
            return next;
        }
    }

    static class FakeReader implements FoodReader {
        String lastText;

        @Override
        public boolean available() {
            return true;
        }

        @Override
        public AiMeal meal(String systemPrompt, String text, byte[] image, String mediaType) {
            lastText = text;
            return new AiMeal("Chicken and rice", List.of(new AiMeal.Item("chicken-breast", 150, null, 0)), null);
        }

        @Override
        public AiRecipePage recipePage(String systemPrompt, String pageText) {
            return new AiRecipePage("Lentil soup", List.of("200 g red lentils", "1 onion"), List.of("Simmer."), "2");
        }
    }

    static class FakeFetcher implements RecipeImportService.PageFetcher {
        String html = "";

        @Override
        public String fetch(URI uri) {
            return html;
        }
    }

    @TestConfiguration
    static class Fakes {
        @Bean
        @Primary
        FakeSender fakeSender() {
            return new FakeSender();
        }

        @Bean
        @Primary
        FakeReader fakeReader() {
            return new FakeReader();
        }

        @Bean
        @Primary
        FakeFetcher fakeFetcher() {
            return new FakeFetcher();
        }
    }

    @Autowired
    private FakeSender sender;
    @Autowired
    private FakeFetcher fetcher;
    @Autowired
    private NotificationService notifications;

    private Session bilel;
    private Session partner;
    private LocalDate today;

    @BeforeEach
    void setUp() throws Exception {
        sender.sent.clear();
        sender.next = PushSender.Result.DELIVERED;
        bilel = register("bilel@example.com", "Bilel", null);
        partner = register("partner@example.com", "Partner", inviteCode(bilel));
        today = LocalDate.now(ZoneId.of("Europe/Paris"));
        for (Session s : List.of(bilel, partner)) {
            mvc.perform(put("/api/profile").session(s.http()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {"displayName":"%s","goal":"%s","sex":"%s","birthYear":1994,"heightCm":%d,
                             "timezone":"Europe/Paris","coachTone":"DIRECT","sharing":{"weight":false,"measurements":false}}
                            """.formatted(s == bilel ? "Bilel" : "Partner", s == bilel ? "RECOMP" : "FAT_LOSS",
                            s == bilel ? "MALE" : "FEMALE", s == bilel ? 180 : 165))).andExpect(status().isOk());
        }
    }

    private ResultActions postJson(Session s, String path, String json) throws Exception {
        return mvc.perform(post(path).session(s.http()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json == null ? "{}" : json));
    }

    private String body(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString();
    }

    private void subscribe(Session s, String endpoint) throws Exception {
        ECPublicKey key = (ECPublicKey) EcKeys.generate().getPublic();
        String json = "{\"endpoint\":\"%s\",\"keys\":{\"p256dh\":\"%s\",\"auth\":\"%s\"}}".formatted(endpoint,
                EcKeys.b64(EcKeys.raw(key)), EcKeys.b64(new byte[16]));
        postJson(s, "/api/notifications/subscriptions", json).andExpect(status().isNoContent());
    }

    // ---- notifications ----

    @Test
    void subscribeTestAndScheduledMorningPlan() throws Exception {
        mvc.perform(get("/api/notifications/config").session(bilel.http())).andExpect(status().isOk())
                .andExpect(jsonPath("$.devices").value(0))
                .andExpect(jsonPath("$.settings.morningAt").value("07:45:00"));
        postJson(bilel, "/api/notifications/test", null).andExpect(status().isBadRequest());

        postJson(bilel, "/api/notifications/subscriptions",
                "{\"endpoint\":\"https://push.example/x\",\"keys\":{\"p256dh\":\"bm9wZQ\",\"auth\":\"bm9wZQ\"}}")
                .andExpect(status().isBadRequest());
        subscribe(bilel, "https://push.example/bilel");
        mvc.perform(get("/api/notifications/config").session(bilel.http()))
                .andExpect(jsonPath("$.devices").value(1))
                .andExpect(jsonPath("$.publicKey").isString());

        postJson(bilel, "/api/notifications/test", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.delivered").value(1));
        assertThat(sender.sent).singleElement().asString().contains("Notifications work");

        UUID id = UUID.fromString(bilel.memberId());
        var morning = today.atTime(LocalTime.of(7, 50)).atZone(ZoneId.of("Europe/Paris")).toInstant();
        assertThat(notifications.runFor(id, morning)).isEqualTo(1);
        assertThat(sender.sent.getLast()).contains("\"title\":\"Today\"").contains("MORNING_PLAN");
        // the scheduler runs every 5 minutes: same window, nothing new
        assertThat(notifications.runFor(id, morning.plusSeconds(300))).isZero();
        // the partner has no device: nothing to do
        assertThat(notifications.runFor(UUID.fromString(partner.memberId()), morning)).isZero();

        mvc.perform(get("/api/notifications/recent").session(bilel.http()))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].kind").value("MORNING_PLAN"));
        mvc.perform(get("/api/notifications/recent").session(partner.http())).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void goneDevicesAreDroppedAndSettingsAreChecked() throws Exception {
        subscribe(partner, "https://push.example/partner");
        sender.next = PushSender.Result.GONE;
        postJson(partner, "/api/notifications/test", null).andExpect(jsonPath("$.delivered").value(0));
        mvc.perform(get("/api/notifications/config").session(partner.http())).andExpect(jsonPath("$.devices").value(0));

        mvc.perform(put("/api/notifications/settings").session(partner.http()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"on\":true,\"quietStart\":\"22:00\",\"quietEnd\":\"08:00\",\"morningAt\":\"07:30\","
                                + "\"eveningAt\":\"20:00\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/notifications/settings").session(partner.http()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"on\":false,\"quietStart\":\"22:00\",\"quietEnd\":\"08:00\",\"morningAt\":\"08:15\","
                                + "\"eveningAt\":\"21:00\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.on").value(false));

        subscribe(partner, "https://push.example/partner2");
        sender.next = PushSender.Result.DELIVERED;
        var morning = today.atTime(LocalTime.of(8, 20)).atZone(ZoneId.of("Europe/Paris")).toInstant();
        assertThat(notifications.runFor(UUID.fromString(partner.memberId()), morning)).isZero();
    }

    // ---- life events ----

    @Test
    void injuryWithRedFlagsSendsToAProfessional() throws Exception {
        postJson(bilel, "/api/programs/from-template/upper-lower-4", null).andExpect(status().isCreated());
        String preview = body(postJson(bilel, "/api/life-events/preview", """
                {"kind":"INJURY","area":"KNEE","pain":3,"painType":"DULL","answers":[]}
                """).andExpect(status().isOk()));
        assertThat((Boolean) JsonPath.read(preview, "$.seeProfessional")).isFalse();
        assertThat((List<?>) JsonPath.read(preview, "$.affected")).isNotEmpty();
        mvc.perform(get("/api/life-events/active").session(bilel.http())).andExpect(jsonPath("$", hasSize(0)));

        String started = body(postJson(bilel, "/api/life-events", """
                {"kind":"INJURY","area":"KNEE","pain":5,"painType":"SHARP","answers":["SWELLING"]}
                """).andExpect(status().isCreated()));
        assertThat((Boolean) JsonPath.read(started, "$.seeProfessional")).isTrue();
        assertThat((List<String>) JsonPath.read(started, "$.redFlags")).containsExactly("Sharp pain");
        String id = JsonPath.read(started, "$.id");

        // private: the partner can't see or end it
        mvc.perform(get("/api/life-events/active").session(partner.http())).andExpect(jsonPath("$", hasSize(0)));
        postJson(partner, "/api/life-events/" + id + "/end", null).andExpect(status().isNotFound());

        postJson(bilel, "/api/life-events", "{\"kind\":\"INJURY\",\"area\":\"KNEE\"}")
                .andExpect(status().isBadRequest());
        postJson(bilel, "/api/life-events/" + id + "/end", null).andExpect(status().isOk());
        mvc.perform(get("/api/life-events/active").session(bilel.http())).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void illnessMovesCaloriesToMaintenanceAndBack() throws Exception {
        logBody(partner, today.toString(), "{\"weightKg\":70}");
        postJson(partner, "/api/food/targets/accept-suggested", null).andExpect(status().isOk());
        int before = JsonPath.read(body(mvc.perform(get("/api/food/profile").session(partner.http()))),
                "$.targets.kcal");

        String started = body(postJson(partner, "/api/life-events", """
                {"kind":"ILLNESS","answers":["ABOVE_NECK"]}
                """).andExpect(status().isCreated()));
        assertThat((Boolean) JsonPath.read(started, "$.lightSessionOk")).isTrue();
        assertThat((Boolean) JsonPath.read(started, "$.canEatAtMaintenance")).isTrue();
        String id = JsonPath.read(started, "$.id");

        postJson(partner, "/api/life-events/" + id + "/maintenance", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.eatingAtMaintenance").value(true));
        int during = JsonPath.read(body(mvc.perform(get("/api/food/profile").session(partner.http()))),
                "$.targets.kcal");
        assertThat(during).isGreaterThan(before);
        postJson(partner, "/api/life-events/" + id + "/maintenance", null).andExpect(status().isBadRequest());

        String ended = body(postJson(partner, "/api/life-events/" + id + "/end", null).andExpect(status().isOk()));
        assertThat((String) JsonPath.read(ended, "$.message")).contains(before + " kcal");
        int after = JsonPath.read(body(mvc.perform(get("/api/food/profile").session(partner.http()))),
                "$.targets.kcal");
        assertThat(after).isEqualTo(before);
    }

    // ---- dashboard ----

    @Test
    void dashboardShowsCompletionAndNeverBodyData() throws Exception {
        logBody(partner, today.toString(), "{\"weightKg\":71.3,\"waistCm\":80.5}");
        String program = body(postJson(partner, "/api/programs/from-template/upper-lower-4", null)
                .andExpect(status().isCreated()));
        String dayId = JsonPath.read(program, "$.days[0].id");
        String slotId = JsonPath.read(program, "$.days[0].slots[0].id");
        String exerciseId = JsonPath.read(program, "$.days[0].slots[0].exercise.id");
        String session = body(postJson(partner, "/api/sessions",
                "{\"programDayId\":\"%s\",\"timeSlot\":\"EVENING\",\"date\":\"%s\"}".formatted(dayId, today))
                .andExpect(status().isCreated()));
        String sessionId = JsonPath.read(session, "$.id");
        postJson(partner, "/api/sessions/" + sessionId + "/sets",
                "{\"slotId\":\"%s\",\"exerciseId\":\"%s\",\"weightKg\":40,\"reps\":8}".formatted(slotId, exerciseId))
                .andExpect(status().isOk());
        postJson(partner, "/api/sessions/" + sessionId + "/finish", null).andExpect(status().isOk());

        String dash = body(mvc.perform(get("/api/household/dashboard").session(bilel.http()))
                .andExpect(status().isOk()));
        assertThat(dash).doesNotContain("71.3").doesNotContain("80.5").doesNotContain("weight");
        assertThat((List<?>) JsonPath.read(dash, "$.members")).hasSize(2);
        assertThat((List<Integer>) JsonPath.read(dash, "$.members[?(@.name=='Partner')].sessionsDone"))
                .containsExactly(1);
        assertThat((List<Integer>) JsonPath.read(dash, "$.members[?(@.name=='Partner')].sessionsPlanned"))
                .containsExactly(4);
        assertThat((List<String>) JsonPath.read(dash, "$.feed[*].text")).anyMatch(t -> t.startsWith("finished"));
        assertThat((Integer) JsonPath.read(dash, "$.goal.done")).isEqualTo(1);
    }

    // ---- food AI ----

    @Test
    void mealEstimateAndRecipeImport() throws Exception {
        postJson(bilel, "/api/food/estimate", "{\"text\":\"grilled chicken with rice\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.label").value("Chicken and rice"))
                .andExpect(jsonPath("$.lines", hasSize(1)))
                .andExpect(jsonPath("$.total.kcal").isNumber());
        postJson(bilel, "/api/food/estimate", "{}").andExpect(status().isBadRequest());
        postJson(bilel, "/api/food/estimate", "{\"image\":\"aGVsbG8=\",\"mediaType\":\"image/gif\"}")
                .andExpect(status().isBadRequest());

        fetcher.html = """
                <script type="application/ld+json">{"@type":"Recipe","name":"Chili","recipeYield":"4",
                "recipeIngredient":["500 g beef mince","400 g kidney beans"],"recipeInstructions":"Cook it all."}</script>
                """;
        postJson(bilel, "/api/recipes/import", "{\"url\":\"https://recipes.example/chili\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Chili"))
                .andExpect(jsonPath("$.byAi").value(false))
                .andExpect(jsonPath("$.ingredientsText").value("500 g beef mince\n400 g kidney beans"));

        fetcher.html = "<html><body><h1>Lentil soup</h1><p>200 g red lentils</p></body></html>";
        postJson(bilel, "/api/recipes/import", "{\"url\":\"https://recipes.example/soup\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Lentil soup"))
                .andExpect(jsonPath("$.byAi").value(true));
        postJson(bilel, "/api/recipes/import", "{\"url\":\"ftp://x\"}").andExpect(status().isBadRequest());
    }
}
