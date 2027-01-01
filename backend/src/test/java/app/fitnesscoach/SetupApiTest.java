package app.fitnesscoach;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.fitnesscoach.member.Experience;
import app.fitnesscoach.training.program.ProgramTemplates;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class SetupApiTest extends ApiTestSupport {

    private ResultActions answer(Session s, String json) throws Exception {
        return mvc.perform(put("/api/setup").session(s.http()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    @Test
    void answersAreKeptSkippedQuestionsChangeNothingAndItShowsOnce() throws Exception {
        Session s = register("new@example.com", "New", null);
        answer(s, "{\"goal\":\"FAT_LOSS\",\"experience\":\"NEW\",\"trainingDays\":3}").andExpect(status().isOk())
                .andExpect(jsonPath("$.setupDone").value(false));
        answer(s, "{\"defaultTimeSlot\":\"EVENING\"}")
                .andExpect(jsonPath("$.goal").value("FAT_LOSS")).andExpect(jsonPath("$.experience").value("NEW"))
                .andExpect(jsonPath("$.trainingDays").value(3));
        answer(s, "{\"trainingDays\":9}").andExpect(status().isBadRequest());
        mvc.perform(get("/api/training/settings").session(s.http()))
                .andExpect(jsonPath("$.defaultTimeSlot").value("EVENING"));
        mvc.perform(get("/api/program-templates/recommended").session(s.http()))
                .andExpect(jsonPath("$.templateKey").value(ProgramTemplates.FULL_BODY));
        mvc.perform(post("/api/setup/done").session(s.http()).with(csrf()))
                .andExpect(jsonPath("$.setupDone").value(true));
        mvc.perform(get("/api/me").session(s.http())).andExpect(jsonPath("$.setupDone").value(true));
    }

    @Test
    void theProgramFollowsTheDaysAndTheExperience() {
        assertThat(recommended(null, null)).isEqualTo(ProgramTemplates.UPPER_LOWER);
        assertThat(recommended(Experience.NEW, null)).isEqualTo(ProgramTemplates.FULL_BODY);
        assertThat(recommended(Experience.EXPERIENCED, 2)).isEqualTo(ProgramTemplates.FULL_BODY);
        assertThat(recommended(Experience.EXPERIENCED, 4)).isEqualTo(ProgramTemplates.UPPER_LOWER);
        assertThat(recommended(Experience.EXPERIENCED, 6)).isEqualTo(ProgramTemplates.PUSH_PULL_LEGS);
        assertThat(recommended(Experience.NEW, 6)).isEqualTo(ProgramTemplates.UPPER_LOWER);
    }

    private static String recommended(Experience experience, Integer days) {
        return ProgramTemplates.recommend(experience, days).templateKey();
    }
}
