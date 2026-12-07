package app.fitnesscoach.coach;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.fitnesscoach.ApiTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

/** The weekly check-in, its proposals and the progress view, through the HTTP API with a real database. */
class CoachApiTest extends ApiTestSupport {

    /** Stands in for Claude: returns a fixed note and records the prompts. */
    static class FakeWriter implements CoachWriter {
        boolean available = true;
        int calls;
        String lastSystem;
        String lastUser;

        @Override
        public boolean available() {
            return available;
        }

        @Override
        public String write(String systemPrompt, String userPrompt) {
            calls++;
            lastSystem = systemPrompt;
            lastUser = userPrompt;
            return "Solid week. Your trend is flat, so the coach suggests a small cut.";
        }
    }

    @TestConfiguration
    static class FakeAi {
        @Bean
        @Primary
        FakeWriter fakeCoachWriter() {
            return new FakeWriter();
        }
    }

    @Autowired
    private FakeWriter writer;

    @Autowired
    private JdbcTemplate jdbc;

    private Session bilel;
    private Session partner;
    private LocalDate weekEnd;

    @BeforeEach
    void setUp() throws Exception {
        writer.available = true;
        writer.calls = 0;
        bilel = register("bilel@example.com", "Bilel", null);
        partner = register("partner@example.com", "Partner", inviteCode(bilel));
        weekEnd = CoachService.weekStart(LocalDate.now(ZoneId.of("Europe/Paris"))).plusDays(6);
        profile(partner, "Partner", "FAT_LOSS", "FEMALE", 1995, 165, "SUPPORTIVE");
        profile(bilel, "Bilel", "RECOMP", "MALE", 1993, 180, "DIRECT");
    }

    private void profile(Session s, String name, String goal, String sex, int birthYear, int height, String tone)
            throws Exception {
        mvc.perform(put("/api/profile").session(s.http()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"%s","goal":"%s","sex":"%s","birthYear":%d,"heightCm":%d,
                                 "timezone":"Europe/Paris","coachTone":"%s","sharing":{"weight":false,"measurements":false}}
                                """.formatted(name, goal, sex, birthYear, height, tone)))
                .andExpect(status().isOk());
    }

    /** Flat weight for the 14 days of the check-in window, every other day. */
    private void flatWeight(Session s, double kg) throws Exception {
        for (int d = 13; d >= 0; d -= 2) {
            logBody(s, weekEnd.minusDays(d).toString(), "{\"weightKg\":%s}".formatted(kg));
        }
    }

    private int kcalTarget(Session s) throws Exception {
        String body = mvc.perform(get("/api/food/profile").session(s.http())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.targets.kcal");
    }

    @Test
    void stalledFatLossProposesACutThatOnlyTheOwnerCanAccept() throws Exception {
        flatWeight(partner, 70);
        mvc.perform(post("/api/food/targets/accept-suggested").session(partner.http()).with(csrf()))
                .andExpect(status().isOk());
        int before = kcalTarget(partner);

        String body = mvc.perform(get("/api/coach/checkin").session(partner.http()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verdict").value("TOO_SLOW"))
                .andExpect(jsonPath("$.stats.weight.weighIns").value(7))
                .andExpect(jsonPath("$.proposals", hasSize(1)))
                .andExpect(jsonPath("$.proposals[0].title").value("Eat 100 kcal less per day"))
                .andExpect(jsonPath("$.proposals[0].status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.proposals[0].id");

        // Asking again doesn't duplicate it.
        mvc.perform(get("/api/coach/checkin").session(partner.http())).andExpect(jsonPath("$.proposals", hasSize(1)));

        // Nobody else can see or decide it.
        mvc.perform(post("/api/coach/proposals/" + id + "/accept").session(bilel.http()).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/coach/checkin").session(bilel.http()))
                .andExpect(jsonPath("$.proposals[?(@.id == '%s')]".formatted(id), hasSize(0)));

        mvc.perform(post("/api/coach/proposals/" + id + "/accept").session(partner.http()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proposal.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.message", containsString("New daily target: " + (before - 100))));
        assertThat(kcalTarget(partner)).isEqualTo(before - 100);

        // A second tap changes nothing, and the next check-in waits before cutting again.
        mvc.perform(post("/api/coach/proposals/" + id + "/accept").session(partner.http()).with(csrf()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/coach/checkin").session(partner.http()))
                .andExpect(jsonPath("$.proposals", hasSize(1)))
                .andExpect(jsonPath("$.proposals[0].status").value("ACCEPTED"))
                .andExpect(jsonPath("$.notes", hasItem(containsString("less than 2 weeks ago"))));
        assertThat(kcalTarget(partner)).isEqualTo(before - 100);
    }

    @Test
    void rejectedProposalIsNotProposedAgainThatWeek() throws Exception {
        flatWeight(partner, 70);
        mvc.perform(post("/api/food/targets/accept-suggested").session(partner.http()).with(csrf()));
        String body = mvc.perform(get("/api/coach/checkin").session(partner.http()))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.proposals[0].id");
        mvc.perform(post("/api/coach/proposals/" + id + "/reject").session(partner.http()).with(csrf()))
                .andExpect(jsonPath("$.proposal.status").value("REJECTED"));
        mvc.perform(get("/api/coach/checkin").session(partner.http()))
                .andExpect(jsonPath("$.proposals", hasSize(1)))
                .andExpect(jsonPath("$.proposals[0].status").value("REJECTED"));
        mvc.perform(get("/api/coach/summary").session(partner.http()))
                .andExpect(jsonPath("$.pendingProposals").value(0));
    }

    @Test
    void recompReviewAfterEightWeeksSwitchesToLeanBulkOnOneTap() throws Exception {
        flatWeight(bilel, 80);
        jdbc.update("UPDATE members SET goal_started_on = ? WHERE id = ?::uuid", weekEnd.minusWeeks(9),
                bilel.memberId());
        String body = mvc.perform(get("/api/coach/checkin").session(bilel.http()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weeksOnGoal").value(9))
                .andExpect(jsonPath("$.proposals[0].kind").value("SWITCH_GOAL"))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.proposals[0].id");

        mvc.perform(post("/api/coach/proposals/" + id + "/accept").session(bilel.http()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message", containsString("lean bulk")));
        mvc.perform(get("/api/me").session(bilel.http())).andExpect(jsonPath("$.goal").value("MUSCLE_GAIN"));
        mvc.perform(get("/api/food/profile").session(bilel.http()))
                .andExpect(jsonPath("$.goalPacePct").value(5.0))
                .andExpect(jsonPath("$.targets.kcal").isNumber());
    }

    @Test
    void noteIsWrittenOnceFromComputedFacts() throws Exception {
        flatWeight(partner, 70);
        mvc.perform(post("/api/coach/checkin/note").session(partner.http()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byAi").value(true))
                .andExpect(jsonPath("$.message", containsString("Solid week")));
        assertThat(writer.lastUser).contains("Goal: fat loss").contains("Weight trend change: 0.00%");
        assertThat(writer.lastSystem).contains("Use only numbers that appear in the facts").contains("warm");

        mvc.perform(post("/api/coach/checkin/note").session(partner.http()).with(csrf()))
                .andExpect(jsonPath("$.message", containsString("Solid week")));
        assertThat(writer.calls).isEqualTo(1);
        mvc.perform(get("/api/coach/checkin").session(partner.http()))
                .andExpect(jsonPath("$.note.byAi").value(true));
    }

    @Test
    void withoutAiTheNoteComesFromATemplate() throws Exception {
        writer.available = false;
        mvc.perform(post("/api/coach/checkin/note").session(bilel.http()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.byAi").value(false))
                .andExpect(jsonPath("$.message", containsString("0 sessions done")));
        assertThat(writer.calls).isZero();
    }

    @Test
    void progressShowsYourOwnTrendAndLiftReferences() throws Exception {
        flatWeight(partner, 70);
        mvc.perform(get("/api/progress?days=60").session(partner.http()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goal").value("FAT_LOSS"))
                .andExpect(jsonPath("$.weight.points", hasSize(7)))
                .andExpect(jsonPath("$.weight.band.aimPct").value(-0.5))
                .andExpect(jsonPath("$.slots.enoughData").value(false));

        mvc.perform(put("/api/progress/lift-references/back-squat").session(bilel.http()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"e1rmKg\":140}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/progress").session(bilel.http()))
                .andExpect(jsonPath("$.lifts[0].exerciseId").value("back-squat"))
                .andExpect(jsonPath("$.lifts[0].referenceKg").value(140.0));
        // The partner's progress never shows Bilel's references.
        mvc.perform(get("/api/progress").session(partner.http())).andExpect(jsonPath("$.lifts", hasSize(0)));

        mvc.perform(put("/api/progress/lift-references/not-a-lift").session(bilel.http()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"e1rmKg\":140}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/progress?days=5").session(bilel.http())).andExpect(status().isBadRequest());
    }
}
