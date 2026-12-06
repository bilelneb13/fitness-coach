package app.fitnesscoach.body;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.fitnesscoach.ApiTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Body data is private by default, shared per category, read-only for the household, invisible to others. */
class BodyDataPrivacyApiTest extends ApiTestSupport {

    private static final String RANGE = "?from=2026-12-01&to=2026-12-31";

    private Session bilel;
    private Session partner;
    private Session outsider;

    @BeforeEach
    void setUp() throws Exception {
        bilel = register("bilel@example.com", "Bilel", null);
        partner = register("partner@example.com", "Partner", inviteCode(bilel));
        outsider = register("outsider@example.com", "Outsider", null);
        logBody(bilel, "2026-12-05", "{\"weightKg\":80.4,\"waistCm\":84.5}");
        logBody(bilel, "2026-12-06", "{\"weightKg\":80.1}");
    }

    @Test
    void ownerSeesAllOwnData() throws Exception {
        mvc.perform(get("/api/members/" + bilel.memberId() + "/body-entries" + RANGE).session(bilel.http()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visible.weight").value(true))
                .andExpect(jsonPath("$.visible.measurements").value(true))
                .andExpect(jsonPath("$.entries", hasSize(2)))
                .andExpect(jsonPath("$.entries[0].weightKg").value(80.4))
                .andExpect(jsonPath("$.entries[0].waistCm").value(84.5));
    }

    @Test
    void partnerSeesNothingByDefault() throws Exception {
        mvc.perform(get("/api/members/" + bilel.memberId() + "/body-entries" + RANGE).session(partner.http()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visible.weight").value(false))
                .andExpect(jsonPath("$.visible.measurements").value(false))
                .andExpect(jsonPath("$.entries", hasSize(0)));
    }

    @Test
    void partnerSeesOnlyTheSharedCategory() throws Exception {
        setSharing(bilel, true, false);

        mvc.perform(get("/api/members/" + bilel.memberId() + "/body-entries" + RANGE).session(partner.http()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visible.weight").value(true))
                .andExpect(jsonPath("$.visible.measurements").value(false))
                .andExpect(jsonPath("$.entries", hasSize(2)))
                .andExpect(jsonPath("$.entries[0].weightKg").value(80.4))
                .andExpect(jsonPath("$.entries[0].waistCm").value(nullValue()));
    }

    @Test
    void entriesWithOnlyHiddenValuesAreLeftOut() throws Exception {
        setSharing(bilel, false, true);

        mvc.perform(get("/api/members/" + bilel.memberId() + "/body-entries" + RANGE).session(partner.http()))
                .andExpect(jsonPath("$.entries", hasSize(1)))
                .andExpect(jsonPath("$.entries[0].date").value("2026-12-05"))
                .andExpect(jsonPath("$.entries[0].weightKg").value(nullValue()))
                .andExpect(jsonPath("$.entries[0].waistCm").value(84.5));
    }

    @Test
    void outsiderGetsNotFoundEvenWhenShared() throws Exception {
        setSharing(bilel, true, true);

        mvc.perform(get("/api/members/" + bilel.memberId() + "/body-entries" + RANGE).session(outsider.http()))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownMemberLooksTheSameAsAnOutsiderView() throws Exception {
        mvc.perform(get("/api/members/00000000-0000-0000-0000-000000000000/body-entries" + RANGE)
                        .session(partner.http()))
                .andExpect(status().isNotFound());
    }

    @Test
    void writesOnlyEverTouchYourOwnData() throws Exception {
        setSharing(bilel, true, true);
        // The partner logs for the same day: it lands in the partner's own data, not Bilel's.
        logBody(partner, "2026-12-06", "{\"weightKg\":62.0}");
        mvc.perform(delete("/api/body-entries/2026-12-05").session(partner.http()).with(csrf()))
                .andExpect(status().isNotFound());

        mvc.perform(get("/api/members/" + bilel.memberId() + "/body-entries" + RANGE).session(bilel.http()))
                .andExpect(jsonPath("$.entries", hasSize(2)))
                .andExpect(jsonPath("$.entries[1].weightKg").value(80.1));
    }

    @Test
    void anonymousRequestsAreRejected() throws Exception {
        mvc.perform(get("/api/members/" + bilel.memberId() + "/body-entries" + RANGE))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void writesWithoutCsrfTokenAreRejected() throws Exception {
        mvc.perform(put("/api/body-entries/2026-12-07").session(bilel.http())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"weightKg\":80.0}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void emptyEntryIsRejected() throws Exception {
        mvc.perform(put("/api/body-entries/2026-12-07").session(bilel.http()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }
}
