package app.fitnesscoach.training;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.fitnesscoach.ApiTestSupport;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** Set types, drops, sides and holds, and the machines they are done on. Uses free sessions: one exercise each. */
class DetailedSetsApiTest extends ApiTestSupport {

    private static final String EX = "$.exercises[0]";

    private Session bilel;
    private Session partner;
    private Session outsider;

    @BeforeEach
    void setUp() throws Exception {
        bilel = register("bilel@example.com", "Bilel", null);
        partner = register("partner@example.com", "Partner", inviteCode(bilel));
        outsider = register("outsider@example.com", "Outsider", null);
    }

    private ResultActions send(Session s, MockHttpServletRequestBuilder r, String json) throws Exception {
        return mvc.perform(r.session(s.http()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static String read(ResultActions r, String path) throws Exception {
        return JsonPath.read(r.andReturn().getResponse().getContentAsString(), path);
    }

    private String start(Session s, String date) throws Exception {
        return read(send(s, post("/api/sessions"), "{\"timeSlot\":\"EVENING\",\"date\":\"" + date + "\"}")
                .andExpect(status().isCreated()), "$.id");
    }

    private ResultActions log(Session s, String session, String exercise, String fields) throws Exception {
        return send(s, post("/api/sessions/" + session + "/sets"),
                "{\"exerciseId\":\"" + exercise + "\"," + fields + "}");
    }

    private void finish(Session s, String session) throws Exception {
        send(s, post("/api/sessions/" + session + "/finish"), "{}").andExpect(status().isOk());
    }

    private String machine(Session s, String json) throws Exception {
        return read(send(s, post("/api/exercises/lat-pulldown/machines"), json).andExpect(status().isCreated()), "$.id");
    }

    private ResultActions choose(Session s, String session, String machineId) throws Exception {
        return send(s, put("/api/sessions/" + session + "/exercises/lat-pulldown/machine"),
                "{\"machineId\":\"" + machineId + "\"}");
    }

    @Test
    void everyDetailOfASetIsKept() throws Exception {
        String s = start(bilel, "2025-03-03");
        log(bilel, s, "lat-pulldown", "\"weightKg\":40,\"reps\":12,\"type\":\"WARM_UP\"").andExpect(status().isOk());
        log(bilel, s, "lat-pulldown", """
                "weightKg":66.75,"addonKg":1.75,"reps":8,"rir":0,"type":"DROP","sides":"ONE_SIDE","otherSideReps":7,
                "pauseSeconds":2,"drops":[{"weightKg":50,"reps":8},{"weightKg":36.75,"addonKg":1.75,"reps":6}]""")
                .andExpect(status().isOk())
                .andExpect(jsonPath(EX + ".logged", hasSize(2)))
                .andExpect(jsonPath(EX + ".logged[0].type").value("WARM_UP"))
                .andExpect(jsonPath(EX + ".logged[1].addonKg").value(1.75))
                .andExpect(jsonPath(EX + ".logged[1].sides").value("ONE_SIDE"))
                .andExpect(jsonPath(EX + ".logged[1].otherSideReps").value(7))
                .andExpect(jsonPath(EX + ".logged[1].pauseSeconds").value(2))
                .andExpect(jsonPath(EX + ".logged[1].drops", hasSize(2)))
                .andExpect(jsonPath(EX + ".logged[1].drops[1].weightKg").value(36.75));
        String id = read(mvc.perform(get("/api/sessions/" + s).session(bilel.http())), EX + ".logged[1].id");
        // A correction replaces everything, drops included.
        send(bilel, put("/api/sessions/" + s + "/sets/" + id), "{\"weightKg\":65,\"reps\":8}")
                .andExpect(status().isOk())
                .andExpect(jsonPath(EX + ".logged[1].type").value("NORMAL"))
                .andExpect(jsonPath(EX + ".logged[1].drops", hasSize(0)))
                .andExpect(jsonPath(EX + ".logged[1].pauseSeconds").value(nullValue()));
    }

    @Test
    void setsThatMakeNoSenseAreRefused() throws Exception {
        String s = start(bilel, "2025-03-03");
        for (String bad : new String[] {
                "\"weightKg\":60,\"reps\":8,\"type\":\"DROP\"",
                "\"weightKg\":60,\"reps\":8,\"drops\":[{\"weightKg\":50,\"reps\":8}]",
                "\"weightKg\":60,\"reps\":8,\"otherSideReps\":7",
                "\"weightKg\":60,\"reps\":1,\"holdSeconds\":30,\"pauseSeconds\":2",
                "\"weightKg\":-10,\"reps\":8"}) {
            log(bilel, s, "lat-pulldown", bad).andExpect(status().isBadRequest());
        }
        // Below zero means help from a machine or a band, which only makes sense with your own bodyweight.
        log(bilel, s, "pull-up", "\"weightKg\":-20,\"reps\":8").andExpect(status().isOk())
                .andExpect(jsonPath(EX + ".logged[0].weightKg").value(-20));
    }

    @Test
    void eachMachineKeepsItsOwnHistoryTargetAndStep() throws Exception {
        String panatta = machine(bilel, """
                {"brand":"Panatta","loading":"CABLE_STACK","stepKg":5,"addonsKg":[3.5,1.75],"seatNote":"Seat 4"}""");
        String cybex = machine(bilel, "{\"brand\":\"Cybex\",\"loading\":\"CABLE_STACK\"}");

        String first = start(bilel, "2025-03-03");
        log(bilel, first, "lat-pulldown", "\"weightKg\":40,\"reps\":12,\"type\":\"WARM_UP\"");
        choose(bilel, first, panatta).andExpect(status().isOk())
                .andExpect(jsonPath(EX + ".machine.brand").value("Panatta"))
                .andExpect(jsonPath(EX + ".machine.addonsKg[0]").value(1.75))
                .andExpect(jsonPath(EX + ".weightStepKg").value(5));
        for (int i = 0; i < 3; i++) {
            log(bilel, first, "lat-pulldown", "\"weightKg\":65,\"reps\":12");
        }
        log(bilel, first, "lat-pulldown", "\"weightKg\":80,\"reps\":1,\"type\":\"WARM_UP\"");
        finish(bilel, first);

        // Next time the same machine is already chosen. Warm-ups don't count, and the step is the machine's.
        String second = start(bilel, "2025-03-06");
        log(bilel, second, "lat-pulldown", "\"weightKg\":30,\"reps\":12,\"type\":\"WARM_UP\"")
                .andExpect(jsonPath(EX + ".machine.id").value(panatta))
                .andExpect(jsonPath(EX + ".lastTime.sets", hasSize(3)))
                .andExpect(jsonPath(EX + ".target.weightKg").value(70));
        // Another machine starts fresh, with the other one shown only as a guide.
        choose(bilel, second, cybex)
                .andExpect(jsonPath(EX + ".lastTime").value(nullValue()))
                .andExpect(jsonPath(EX + ".target.weightKg").value(nullValue()))
                .andExpect(jsonPath(EX + ".elsewhere.machineName").value("Panatta"))
                .andExpect(jsonPath(EX + ".elsewhere.sets", hasSize(3)));

        mvc.perform(get("/api/exercises/lat-pulldown/machines").session(bilel.http()))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].machine.brand").value("Panatta"))
                .andExpect(jsonPath("$[0].bestKg").value(65))
                .andExpect(jsonPath("$[0].bestReps").value(12))
                .andExpect(jsonPath("$[1].bestKg").value(nullValue()));
    }

    @Test
    void machinesAreSharedButSeatsAndBestsArePersonal() throws Exception {
        String id = machine(bilel, "{\"brand\":\"Panatta\",\"loading\":\"PLATE_LOADED\",\"seatNote\":\"Seat 4\"}");
        String s = start(bilel, "2025-03-03");
        choose(bilel, s, id);
        log(bilel, s, "lat-pulldown", "\"weightKg\":65,\"reps\":8");
        finish(bilel, s);

        mvc.perform(get("/api/exercises/lat-pulldown/machines").session(partner.http()))
                .andExpect(jsonPath("$[0].machine.brand").value("Panatta"))
                .andExpect(jsonPath("$[0].machine.seatNote").value(nullValue()))
                .andExpect(jsonPath("$[0].bestKg").value(nullValue()));
        send(partner, put("/api/machines/" + id),
                "{\"brand\":\"Panatta\",\"loading\":\"PLATE_LOADED\",\"seatNote\":\"Seat 2\"}").andExpect(status().isOk());
        mvc.perform(get("/api/exercises/lat-pulldown/machines").session(bilel.http()))
                .andExpect(jsonPath("$[0].machine.seatNote").value("Seat 4"));

        mvc.perform(get("/api/exercises/lat-pulldown/machines").session(outsider.http()))
                .andExpect(jsonPath("$", hasSize(0)));
        send(outsider, put("/api/machines/" + id), "{\"brand\":\"X\",\"loading\":\"PLATE_LOADED\"}")
                .andExpect(status().isNotFound());
        String other = start(outsider, "2025-03-03");
        choose(outsider, other, id).andExpect(status().isNotFound());
        String mine = start(bilel, "2025-03-04");
        send(bilel, put("/api/sessions/" + mine + "/exercises/leg-press/machine"), "{\"machineId\":\"" + id + "\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void timedExercisesProgressInSeconds() throws Exception {
        String s = start(bilel, "2025-03-03");
        for (int i = 0; i < 3; i++) {
            log(bilel, s, "plank", "\"weightKg\":0,\"reps\":1,\"holdSeconds\":10").andExpect(status().isOk());
        }
        finish(bilel, s);
        String next = start(bilel, "2025-03-06");
        log(bilel, next, "plank", "\"weightKg\":0,\"reps\":1,\"holdSeconds\":11")
                .andExpect(jsonPath(EX + ".timed").value(true))
                .andExpect(jsonPath(EX + ".target.reps[0]").value(11));
    }
}
