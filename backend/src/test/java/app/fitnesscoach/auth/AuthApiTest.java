package app.fitnesscoach.auth;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.fitnesscoach.ApiTestSupport;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;

class AuthApiTest extends ApiTestSupport {

    @Test
    void registerCreatesHouseholdAndSignsIn() throws Exception {
        Session bilel = register("Bilel@Example.com", "Bilel", null);

        mvc.perform(get("/api/me").session(bilel.http()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bilel@example.com"))
                .andExpect(jsonPath("$.sharing.weight").value(false))
                .andExpect(jsonPath("$.sharing.measurements").value(false));
    }

    @Test
    void secondPersonJoinsWithInviteCode() throws Exception {
        Session bilel = register("bilel@example.com", "Bilel", null);
        Session partner = register("partner@example.com", "Partner", inviteCode(bilel).toLowerCase());

        mvc.perform(get("/api/household").session(partner.http()))
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.members[1].me").value(true));
    }

    @Test
    void householdIsLimitedToTwoProfiles() throws Exception {
        Session bilel = register("bilel@example.com", "Bilel", null);
        String code = inviteCode(bilel);
        register("partner@example.com", "Partner", code);

        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"third@example.com","password":"correct horse battery",
                                 "displayName":"Third","inviteCode":"%s"}""".formatted(code)))
                .andExpect(status().isConflict());
    }

    @Test
    void wrongInviteCodeIsRejected() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"x@example.com","password":"correct horse battery",
                                 "displayName":"X","inviteCode":"NOPE123"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shortPasswordIsRejected() throws Exception {
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"x@example.com\",\"password\":\"short\",\"displayName\":\"X\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void loginAndLogout() throws Exception {
        register("bilel@example.com", "Bilel", null);
        MockHttpSession session = new MockHttpSession();

        mvc.perform(post("/api/auth/login").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bilel@example.com\",\"password\":\"wrong password!\"}"))
                .andExpect(status().isUnauthorized());

        var result = mvc.perform(post("/api/auth/login").session(session).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"bilel@example.com\",\"password\":\"correct horse battery\"}"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession signedIn = (MockHttpSession) result.getRequest().getSession(false);

        mvc.perform(get("/api/me").session(signedIn)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").session(signedIn).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/me").session(signedIn)).andExpect(status().isUnauthorized());
    }
}
