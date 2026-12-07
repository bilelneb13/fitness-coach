package app.fitnesscoach;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Base for API tests. They run against a real PostgreSQL (see README: local database or the CI service),
 * and every test starts from empty tables.
 */
@SpringBootTest(properties = "coach.push.scheduler-enabled=false")
@AutoConfigureMockMvc
public abstract class ApiTestSupport {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void cleanDatabase() {
        jdbc.execute("TRUNCATE body_entries, members, households CASCADE");
    }

    /** A signed-in person: their browser session and their member id. */
    public record Session(MockHttpSession http, String memberId) {
    }

    protected Session register(String email, String name, String inviteCode) throws Exception {
        String invite = inviteCode == null ? "null" : "\"" + inviteCode + "\"";
        MvcResult result = mvc.perform(post("/api/auth/register").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"correct horse battery","displayName":"%s","inviteCode":%s}
                                """.formatted(email, name, invite)))
                .andExpect(status().isCreated())
                .andReturn();
        String id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return new Session((MockHttpSession) result.getRequest().getSession(false), id);
    }

    protected String inviteCode(Session s) throws Exception {
        String body = mvc.perform(get("/api/household").session(s.http()))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.inviteCode");
    }

    protected void logBody(Session s, String date, String json) throws Exception {
        mvc.perform(put("/api/body-entries/" + date).session(s.http()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk());
    }

    protected void setSharing(Session s, boolean weight, boolean measurements) throws Exception {
        mvc.perform(put("/api/profile").session(s.http()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"displayName":"Someone","goal":"RECOMP","timezone":"Europe/Paris",
                                 "coachTone":"DIRECT","sharing":{"weight":%s,"measurements":%s}}
                                """.formatted(weight, measurements)))
                .andExpect(status().isOk());
    }
}
