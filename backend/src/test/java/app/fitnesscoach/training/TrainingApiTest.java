package app.fitnesscoach.training;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import app.fitnesscoach.ApiTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Programs, sessions, progression, swaps, blocks and together sessions, through the HTTP API. */
@SuppressWarnings("unchecked")
class TrainingApiTest extends ApiTestSupport {

    private Session bilel;
    private Session partner;
    private Session outsider;

    @BeforeEach
    void setUp() throws Exception {
        bilel = register("bilel@example.com", "Bilel", null);
        partner = register("partner@example.com", "Partner", inviteCode(bilel));
        outsider = register("outsider@example.com", "Outsider", null);
    }

    // ---- helpers ----

    private ResultActions postJson(Session s, String path, String json) throws Exception {
        return mvc.perform(post(path).session(s.http()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json == null ? "{}" : json));
    }

    private ResultActions putJson(Session s, String path, String json) throws Exception {
        return mvc.perform(put(path).session(s.http()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String body(ResultActions r) throws Exception {
        return r.andReturn().getResponse().getContentAsString();
    }

    private String adoptUpperLower(Session s) throws Exception {
        return body(postJson(s, "/api/programs/from-template/upper-lower-4", null).andExpect(status().isCreated()));
    }

    private String start(Session s, String dayId, String extra) throws Exception {
        String json = "{\"programDayId\":\"%s\",\"timeSlot\":\"EVENING\",\"date\":\"2025-03-03\"%s}"
                .formatted(dayId, extra == null ? "" : "," + extra);
        return body(postJson(s, "/api/sessions", json).andExpect(status().isCreated()));
    }

    private String logSet(Session s, String sessionId, String slotId, String exerciseId, double kg, int reps)
            throws Exception {
        return body(postJson(s, "/api/sessions/" + sessionId + "/sets",
                "{\"slotId\":\"%s\",\"exerciseId\":\"%s\",\"weightKg\":%s,\"reps\":%d}"
                        .formatted(slotId, exerciseId, kg, reps)).andExpect(status().isOk()));
    }

    private void finish(Session s, String sessionId) throws Exception {
        postJson(s, "/api/sessions/" + sessionId + "/finish", null).andExpect(status().isOk());
    }

    // ---- programs ----

    @Test
    void templateBecomesTheActiveProgram() throws Exception {
        mvc.perform(get("/api/programs/active").session(partner.http())).andExpect(status().isNoContent());
        adoptUpperLower(partner);
        mvc.perform(get("/api/programs/active").session(partner.http()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("TEMPLATE"))
                .andExpect(jsonPath("$.days", hasSize(4)))
                .andExpect(jsonPath("$.days[0].slots[0].exercise.id").value("dumbbell-bench-press"))
                .andExpect(jsonPath("$.weeklySets.Chest").value(8.0))
                .andExpect(jsonPath("$.pendingProposals").value(0));
        // Programs are private: nobody else sees it, not even the partner.
        mvc.perform(get("/api/programs/active").session(bilel.http())).andExpect(status().isNoContent());
    }

    @Test
    void importPreviewSaveAndAcceptAProposal() throws Exception {
        String preview = body(postJson(bilel, "/api/programs/import/preview", """
                {"text":"Push\\nBench press 4x8\\nIncline DB press 3x8-12\\nLateral raises 3x15-20\\nPull\\nLat pulldown 3x8-12\\nBarbell curl 3x10-12\\nLegs\\nSquat 4x6-10\\nZercher thing 3x8"}
                """).andExpect(status().isOk())
                .andExpect(jsonPath("$.days", hasSize(3)))
                .andExpect(jsonPath("$.days[0].exercises[0].match.id").value("barbell-bench-press"))
                .andExpect(jsonPath("$.days[0].exercises[0].confidence").value("EXACT"))
                .andExpect(jsonPath("$.days[2].exercises[1].confidence").value("NONE")));
        assertThatJson(preview);

        String created = body(postJson(bilel, "/api/programs", """
                {"name":"My split","days":[
                  {"name":"Push","cardioFinisher":true,"slots":[
                    {"exerciseId":"barbell-bench-press","sets":4,"repMin":8,"repMax":8},
                    {"exerciseId":"incline-dumbbell-press","sets":3,"repMin":8,"repMax":12}]},
                  {"name":"Pull","cardioFinisher":false,"slots":[
                    {"exerciseId":"lat-pulldown","sets":3,"repMin":8,"repMax":12}]},
                  {"name":"Legs","cardioFinisher":true,"slots":[
                    {"exerciseId":"back-squat","sets":4,"repMin":6,"repMax":10}]}]}
                """).andExpect(status().isCreated())
                .andExpect(jsonPath("$.source").value("IMPORTED")));
        String programId = JsonPath.read(created, "$.id");

        String proposals = body(mvc.perform(get("/api/programs/" + programId + "/proposals").session(bilel.http()))
                .andExpect(status().isOk()));
        List<String> titles = JsonPath.read(proposals, "$[*].title");
        assertThatContains(titles, "Barbell bench press: use a 6–10 rep range instead of 8");

        String id = ((List<String>) JsonPath.read(proposals, "$[?(@.changeType == 'SET_REP_RANGE')].id")).get(0);
        postJson(bilel, "/api/proposals/" + id + "/accept", null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACCEPTED"));
        mvc.perform(get("/api/programs/active").session(bilel.http()))
                .andExpect(jsonPath("$.days[0].slots[0].repMin").value(6))
                .andExpect(jsonPath("$.days[0].slots[0].repMax").value(10));

        // A rejected proposal is not proposed again.
        String rejectId = ((List<String>) JsonPath.read(proposals, "$[?(@.changeType != 'SET_REP_RANGE')].id")).get(0);
        postJson(bilel, "/api/proposals/" + rejectId + "/reject", null).andExpect(jsonPath("$.status").value("REJECTED"));
        String after = body(postJson(bilel, "/api/programs/" + programId + "/proposals/refresh", null)
                .andExpect(status().isOk()));
        List<String> ids = JsonPath.read(after, "$[*].id");
        org.assertj.core.api.Assertions.assertThat(ids).doesNotContain(rejectId, id);

        // The partner cannot act on Bilel's proposals.
        String other = ids.get(0);
        postJson(partner, "/api/proposals/" + other + "/accept", null).andExpect(status().isNotFound());
    }

    private static void assertThatJson(String json) {
        org.assertj.core.api.Assertions.assertThat(json).isNotBlank();
    }

    private static void assertThatContains(List<String> list, String item) {
        org.assertj.core.api.Assertions.assertThat(list).contains(item);
    }

    @Test
    void editingKeepsSlotIdsAndRemovesWhatWasLeftOut() throws Exception {
        String program = adoptUpperLower(partner);
        String programId = JsonPath.read(program, "$.id");
        String day0 = JsonPath.read(program, "$.days[0].id");
        String slot0 = JsonPath.read(program, "$.days[0].slots[0].id");
        putJson(partner, "/api/programs/" + programId, """
                {"name":"Mine","days":[{"id":"%s","name":"Upper","cardioFinisher":false,"slots":[
                  {"id":"%s","exerciseId":"machine-chest-press","sets":3,"repMin":8,"repMax":12},
                  {"exerciseId":"face-pull","sets":2,"repMin":12,"repMax":15}]}]}
                """.formatted(day0, slot0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mine"))
                .andExpect(jsonPath("$.days", hasSize(1)))
                .andExpect(jsonPath("$.days[0].id").value(day0))
                .andExpect(jsonPath("$.days[0].slots[0].id").value(slot0))
                .andExpect(jsonPath("$.days[0].slots[0].exercise.id").value("machine-chest-press"))
                .andExpect(jsonPath("$.days[0].slots[1].exercise.id").value("face-pull"));
        putJson(bilel, "/api/programs/" + programId, "{\"name\":\"x\",\"days\":[{\"name\":\"d\",\"slots\":[{\"exerciseId\":\"plank\",\"sets\":1,\"repMin\":1,\"repMax\":1}]}]}")
                .andExpect(status().isNotFound());
    }

    // ---- sessions and progression ----

    @Test
    void doubleProgressionAcrossSessions() throws Exception {
        String program = adoptUpperLower(partner);
        String day = JsonPath.read(program, "$.days[0].id");
        String slot = JsonPath.read(program, "$.days[0].slots[1].id"); // lat pulldown 3 x 8-12

        String first = start(partner, day, null);
        String s1 = JsonPath.read(first, "$.id");
        mvc.perform(get("/api/sessions/" + s1).session(partner.http()))
                .andExpect(jsonPath("$.exercises[1].target.reason").value("FIRST_TIME"))
                .andExpect(jsonPath("$.cardio.planned").value(true))
                .andExpect(jsonPath("$.mobility.plan.drills[0].inMinimum").value(true));
        logSet(partner, s1, slot, "lat-pulldown", 40, 12);
        logSet(partner, s1, slot, "lat-pulldown", 40, 10);
        logSet(partner, s1, slot, "lat-pulldown", 40, 9);
        finish(partner, s1);

        String s2 = JsonPath.read(start(partner, day, null), "$.id");
        String view = body(mvc.perform(get("/api/sessions/" + s2).session(partner.http()))
                .andExpect(jsonPath("$.exercises[1].target.reason").value("ADD_REPS"))
                .andExpect(jsonPath("$.exercises[1].target.weightKg").value(40))
                .andExpect(jsonPath("$.exercises[1].lastTime.sets", hasSize(3))));
        List<Integer> reps = JsonPath.read(view, "$.exercises[1].target.reps");
        org.assertj.core.api.Assertions.assertThat(reps).containsExactly(12, 11, 10);
        logSet(partner, s2, slot, "lat-pulldown", 40, 12);
        logSet(partner, s2, slot, "lat-pulldown", 40, 12);
        logSet(partner, s2, slot, "lat-pulldown", 40, 12);
        finish(partner, s2);

        String s3 = JsonPath.read(start(partner, day, null), "$.id");
        mvc.perform(get("/api/sessions/" + s3).session(partner.http()))
                .andExpect(jsonPath("$.exercises[1].target.reason").value("ADD_WEIGHT"))
                .andExpect(jsonPath("$.exercises[1].target.weightKg").value(42.5));

        mvc.perform(get("/api/exercises/lat-pulldown/history").session(partner.http()))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].machineId").value(nullValue()))
                .andExpect(jsonPath("$[0].estimatedOneRepMaxKg").value(56.0));
        mvc.perform(get("/api/exercises/lat-pulldown/guide").session(partner.http()))
                .andExpect(jsonPath("$.steps.length()").value(4)).andExpect(jsonPath("$.mistakes.length()").value(3));
        mvc.perform(get("/api/exercises/nope/guide").session(partner.http())).andExpect(status().isNotFound());
    }

    @Test
    void comparesWithTheLastSessionInTheSameConditions() throws Exception {
        String program = adoptUpperLower(partner);
        String day = JsonPath.read(program, "$.days[0].id");
        String slot = JsonPath.read(program, "$.days[0].slots[1].id");

        String fasted = JsonPath.read(start(partner, day, null), "$.id");
        putJson(partner, "/api/sessions/" + fasted + "/last-meal", "{\"lastMeal\":\"FASTED\"}")
                .andExpect(jsonPath("$.lastMeal").value("FASTED")).andExpect(jsonPath("$.dayPart").value("EVENING"));
        logSet(partner, fasted, slot, "lat-pulldown", 40, 8);
        finish(partner, fasted);
        String fed = JsonPath.read(start(partner, day, null), "$.id");
        putJson(partner, "/api/sessions/" + fed + "/last-meal", "{\"lastMeal\":\"TWO_HOURS\"}").andExpect(status().isOk());
        logSet(partner, fed, slot, "lat-pulldown", 50, 8);
        finish(partner, fed);

        String now = JsonPath.read(start(partner, day, null), "$.id");
        putJson(partner, "/api/sessions/" + now + "/last-meal", "{\"lastMeal\":\"FASTED\"}")
                .andExpect(jsonPath("$.exercises[1].comparison").value(nullValue()));
        logSet(partner, now, slot, "lat-pulldown", 45, 8);
        mvc.perform(get("/api/sessions/" + now).session(partner.http()))
                .andExpect(jsonPath("$.exercises[1].comparison.verdict").value("BETTER"))
                .andExpect(jsonPath("$.exercises[1].comparison.sameConditions").value(true))
                .andExpect(jsonPath("$.exercises[1].comparison.lastMeal").value("FASTED"));
        putJson(partner, "/api/sessions/" + now + "/last-meal", "{\"lastMeal\":\"THREE_HOURS\"}")
                .andExpect(jsonPath("$.exercises[1].comparison.verdict").value("LOWER"));
        finish(partner, now);

        // An earlier workout is never compared with a later one, and other conditions are said.
        mvc.perform(get("/api/sessions/" + fed).session(partner.http()))
                .andExpect(jsonPath("$.exercises[1].comparison.sameConditions").value(false))
                .andExpect(jsonPath("$.exercises[1].comparison.verdict").value("BETTER"));
        mvc.perform(get("/api/sessions/" + fasted).session(partner.http()))
                .andExpect(jsonPath("$.exercises[1].comparison").value(nullValue()));
    }

    @Test
    void swapKeepsEachExercisesHistoryAndTheSlotRemembers() throws Exception {
        String program = adoptUpperLower(partner);
        String day = JsonPath.read(program, "$.days[0].id");
        String slot = JsonPath.read(program, "$.days[0].slots[0].id"); // dumbbell bench press

        String s1 = JsonPath.read(start(partner, day, null), "$.id");
        String alternatives = body(mvc.perform(get("/api/exercises/dumbbell-bench-press/alternatives").session(partner.http()))
                .andExpect(status().isOk()));
        List<String> altIds = JsonPath.read(alternatives, "$[*].id");
        org.assertj.core.api.Assertions.assertThat(altIds).contains("machine-chest-press").doesNotContain("dumbbell-bench-press");
        org.assertj.core.api.Assertions.assertThat(altIds.subList(0, 3)).allMatch(id -> !id.contains("fly"));

        postJson(partner, "/api/sessions/" + s1 + "/swaps",
                "{\"slotId\":\"%s\",\"exerciseId\":\"machine-chest-press\",\"permanent\":false}".formatted(slot))
                .andExpect(jsonPath("$.exercises[0].exercise.id").value("machine-chest-press"))
                .andExpect(jsonPath("$.exercises[0].plannedExercise.id").value("dumbbell-bench-press"))
                .andExpect(jsonPath("$.exercises[0].swapped").value(true));
        logSet(partner, s1, slot, "machine-chest-press", 30, 10);
        finish(partner, s1);

        // Next time the program exercise is back, with no own history yet: the slot shows what was done instead.
        String s2 = JsonPath.read(start(partner, day, null), "$.id");
        mvc.perform(get("/api/sessions/" + s2).session(partner.http()))
                .andExpect(jsonPath("$.exercises[0].exercise.id").value("dumbbell-bench-press"))
                .andExpect(jsonPath("$.exercises[0].swapped").value(false))
                .andExpect(jsonPath("$.exercises[0].lastTime").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].slotLastTime.exerciseName").value("Machine chest press"));

        // Swapping again picks up the machine's own progression.
        postJson(partner, "/api/sessions/" + s2 + "/swaps",
                "{\"slotId\":\"%s\",\"exerciseId\":\"machine-chest-press\",\"permanent\":true}".formatted(slot))
                .andExpect(jsonPath("$.exercises[0].swapped").value(false))
                .andExpect(jsonPath("$.exercises[0].lastTime.sets[0].weightKg").value(30))
                .andExpect(jsonPath("$.exercises[0].target.reason").value("ADD_REPS"));
        mvc.perform(get("/api/programs/active").session(partner.http()))
                .andExpect(jsonPath("$.days[0].slots[0].exercise.id").value("machine-chest-press"))
                .andExpect(jsonPath("$.days[0].slots[0].id").value(slot));
    }

    @Test
    void neverMissTwiceLeadsWithTheMissedBlock() throws Exception {
        String program = adoptUpperLower(partner);
        String upperA = JsonPath.read(program, "$.days[0].id"); // has the cardio finisher
        for (int i = 0; i < 2; i++) {
            String s = JsonPath.read(start(partner, upperA, null), "$.id");
            putJson(partner, "/api/sessions/" + s + "/blocks", "{\"mobility\":\"MINIMUM\"}").andExpect(status().isOk());
            finish(partner, s); // cardio left unchecked: counts as skipped
        }
        mvc.perform(get("/api/training/today").session(partner.http()))
                .andExpect(jsonPath("$.cardio").value("MISSED_TWICE"))
                .andExpect(jsonPath("$.mobility").value("ON_TRACK"))
                .andExpect(jsonPath("$.nudges[0]", startsWith("Cardio finisher skipped twice")));

        String lowerA = JsonPath.read(program, "$.days[1].id"); // no finisher planned normally
        mvc.perform(post("/api/sessions").session(partner.http()).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"programDayId\":\"%s\",\"timeSlot\":\"FASTED_MORNING\"}".formatted(lowerA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.leadWith").value("CARDIO"))
                .andExpect(jsonPath("$.cardio.planned").value(true))
                .andExpect(jsonPath("$.timeSlot").value("FASTED_MORNING"));
    }

    @Test
    void drillsAreTickedAndRoutinesAreChangedPerArea() throws Exception {
        String program = adoptUpperLower(partner);
        String upperA = JsonPath.read(program, "$.days[0].id");
        String first = start(partner, upperA, null);
        String s = JsonPath.read(first, "$.id");
        assertThat((String) JsonPath.read(first, "$.area")).isEqualTo("UPPER");
        assertThat((Boolean) JsonPath.read(first, "$.stretching.plan.custom")).isFalse();

        putJson(partner, "/api/sessions/" + s + "/drills", "{\"phase\":\"BEFORE\",\"done\":[\"arm-circles\"]}")
                .andExpect(jsonPath("$.mobility.plan.drills[0].done").value(true))
                .andExpect(jsonPath("$.mobility.plan.drills[1].done").value(false))
                .andExpect(jsonPath("$.mobility.status").doesNotExist());
        putJson(partner, "/api/sessions/" + s + "/drills",
                "{\"phase\":\"BEFORE\",\"done\":[\"arm-circles\",\"cat-cow\",\"easy-push-ups\"]}")
                .andExpect(jsonPath("$.mobility.status").value("MINIMUM"));

        // A changed routine is kept for the area, in the order given, and can be reset.
        putJson(partner, "/api/routines/UPPER/AFTER", "{\"drillIds\":[\"childs-pose\",\"neck-stretch\"]}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.custom").value(true));
        putJson(partner, "/api/routines/UPPER/AFTER", "{\"drillIds\":[\"neck-stretch\",\"childs-pose\"]}")
                .andExpect(jsonPath("$.drills[0].id").value("neck-stretch"));
        putJson(partner, "/api/sessions/" + s + "/drills",
                "{\"phase\":\"AFTER\",\"done\":[\"childs-pose\",\"neck-stretch\"]}")
                .andExpect(jsonPath("$.stretching.plan.drills", hasSize(2)))
                .andExpect(jsonPath("$.stretching.status").value("DONE"))
                .andExpect(jsonPath("$.mobility.status").value("MINIMUM"));
        putJson(partner, "/api/routines/UPPER/AFTER", "{\"drillIds\":[\"arm-circles\"]}")
                .andExpect(status().isBadRequest()); // a moving drill is not a stretch

        putJson(partner, "/api/sessions/" + s + "/area", "{\"area\":\"BACK\"}")
                .andExpect(jsonPath("$.area").value("BACK"))
                .andExpect(jsonPath("$.mobility.plan.drills[0].id").value("cat-cow"));
        putJson(partner, "/api/sessions/" + s + "/area", "{\"area\":null}")
                .andExpect(jsonPath("$.area").value("UPPER"));

        mvc.perform(delete("/api/routines/UPPER/AFTER").session(partner.http()).with(csrf()))
                .andExpect(jsonPath("$.custom").value(false)).andExpect(jsonPath("$.drills", hasSize(5)));
        mvc.perform(delete("/api/sessions/" + s).session(partner.http()).with(csrf())).andExpect(status().isNoContent());
    }

    @Test
    void togetherSessionSharesWarmUpAndFinisher() throws Exception {
        String bilelDay = JsonPath.read(adoptUpperLower(bilel), "$.days[1].id"); // Lower A, no finisher
        String partnerDay = JsonPath.read(adoptUpperLower(partner), "$.days[0].id"); // Upper A, finisher

        String bs = JsonPath.read(start(bilel, bilelDay, null), "$.id");
        String together = body(postJson(bilel, "/api/sessions/" + bs + "/together", null).andExpect(status().isOk()));
        String togetherId = JsonPath.read(together, "$.together.id");

        mvc.perform(get("/api/training/today").session(partner.http()))
                .andExpect(jsonPath("$.togetherInvites", hasSize(0))); // the invite is for a past date, not today
        String ps = JsonPath.read(start(partner, partnerDay, "\"togetherId\":\"%s\"".formatted(togetherId)), "$.id");

        putJson(partner, "/api/sessions/" + ps + "/blocks", "{\"mobility\":\"DONE\",\"cardio\":\"MINIMUM\"}")
                .andExpect(jsonPath("$.together.partners[0]").value("Bilel"));
        mvc.perform(get("/api/sessions/" + bs).session(bilel.http()))
                .andExpect(jsonPath("$.mobility.status").value("DONE"))
                .andExpect(jsonPath("$.cardio.planned").value(true))
                .andExpect(jsonPath("$.cardio.status").value("MINIMUM"))
                .andExpect(jsonPath("$.together.partners[0]").value("Partner"));

        // Separate lifts: each sees only their own exercises, and nobody else can open the session.
        mvc.perform(get("/api/sessions/" + bs).session(partner.http())).andExpect(status().isNotFound());
        mvc.perform(get("/api/sessions/" + bs).session(outsider.http())).andExpect(status().isNotFound());
        postJson(outsider, "/api/sessions", "{\"togetherId\":\"%s\",\"date\":\"2025-03-03\"}".formatted(togetherId))
                .andExpect(status().isNotFound());
    }

    @Test
    void oneOpenSessionAtATimeAndSetsCanBeCorrected() throws Exception {
        String day = JsonPath.read(adoptUpperLower(partner), "$.days[0].id");
        String s = JsonPath.read(start(partner, day, null), "$.id");
        postJson(partner, "/api/sessions", "{\"programDayId\":\"%s\"}".formatted(day)).andExpect(status().isConflict());

        String afterExtra = body(postJson(partner, "/api/sessions/" + s + "/sets",
                "{\"exerciseId\":\"plank\",\"weightKg\":0,\"reps\":45}").andExpect(status().isOk()));
        String setId = JsonPath.read(afterExtra, "$.exercises[-1].logged[0].id");
        putJson(partner, "/api/sessions/" + s + "/sets/" + setId, "{\"weightKg\":0,\"reps\":60,\"rir\":2}")
                .andExpect(jsonPath("$.exercises[-1].logged[0].reps").value(60))
                .andExpect(jsonPath("$.exercises[-1].logged[0].rir").value(2));
        postJson(partner, "/api/sessions/" + s + "/sets",
                "{\"exerciseId\":\"no-such-exercise\",\"weightKg\":0,\"reps\":5}").andExpect(status().isBadRequest());
        postJson(bilel, "/api/sessions/" + s + "/sets", "{\"exerciseId\":\"plank\",\"weightKg\":0,\"reps\":5}")
                .andExpect(status().isNotFound());
    }

    @Test
    void anAddedExerciseCanBeRemovedButProgramSetsStay() throws Exception {
        String program = adoptUpperLower(partner);
        String day = JsonPath.read(program, "$.days[0].id");
        String slot = JsonPath.read(program, "$.days[0].slots[0].id");
        String s = JsonPath.read(start(partner, day, null), "$.id");
        logSet(partner, s, slot, "dumbbell-bench-press", 20, 10);
        for (String exercise : new String[] {"plank", "dumbbell-bench-press"}) {
            postJson(partner, "/api/sessions/" + s + "/sets",
                    "{\"exerciseId\":\"%s\",\"weightKg\":5,\"reps\":5}".formatted(exercise)).andExpect(status().isOk());
        }
        String url = "/api/sessions/" + s + "/exercises/";
        mvc.perform(delete(url + "plank").session(bilel.http()).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(delete(url + "plank").session(partner.http()).with(csrf())).andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[?(@.exercise.id=='plank')]", hasSize(0)));
        mvc.perform(delete(url + "dumbbell-bench-press").session(partner.http()).with(csrf())).andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[?(@.exercise.id=='dumbbell-bench-press')]", hasSize(1)))
                .andExpect(jsonPath("$.exercises[0].logged", hasSize(1)));
    }

    @Test
    void aFinishedWorkoutCanBeDeletedAndTakesItsInviteAlong() throws Exception {
        String s = JsonPath.read(body(postJson(bilel, "/api/sessions", "{}").andExpect(status().isCreated())), "$.id");
        postJson(bilel, "/api/sessions/" + s + "/sets", "{\"exerciseId\":\"plank\",\"weightKg\":0,\"reps\":5}")
                .andExpect(status().isOk());
        postJson(bilel, "/api/sessions/" + s + "/together", null).andExpect(status().isOk());
        postJson(bilel, "/api/sessions/" + s + "/finish", null).andExpect(status().isOk());
        mvc.perform(get("/api/training/today").session(partner.http()))
                .andExpect(jsonPath("$.togetherInvites", hasSize(1)));

        mvc.perform(delete("/api/sessions/" + s).session(partner.http()).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(delete("/api/sessions/" + s).session(bilel.http()).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/training/today").session(bilel.http())).andExpect(jsonPath("$.recent", hasSize(0)));
        mvc.perform(get("/api/training/today").session(partner.http()))
                .andExpect(jsonPath("$.togetherInvites", hasSize(0)));
    }

    @Test
    void aFinishedWorkoutShowsWhatWasDoneAfterTheProgramChanged() throws Exception {
        String program = adoptUpperLower(partner);
        String day = JsonPath.read(program, "$.days[0].id");
        String slot0 = JsonPath.read(program, "$.days[0].slots[0].id");
        String slot1 = JsonPath.read(program, "$.days[0].slots[1].id");
        String second = JsonPath.read(program, "$.days[0].slots[1].exercise.id");
        String s = JsonPath.read(start(partner, day, null), "$.id");
        logSet(partner, s, slot0, "dumbbell-bench-press", 20, 10);
        logSet(partner, s, slot1, second, 40, 9);
        postJson(partner, "/api/sessions/" + s + "/finish", null).andExpect(status().isOk());

        // One slot gets another exercise, and the other leaves the program.
        putJson(partner, "/api/programs/" + JsonPath.read(program, "$.id"), """
                {"name":"Mine","days":[{"id":"%s","name":"Upper","cardioFinisher":false,"slots":[
                  {"id":"%s","exerciseId":"machine-chest-press","sets":3,"repMin":8,"repMax":12}]}]}
                """.formatted(day, slot0)).andExpect(status().isOk());

        mvc.perform(get("/api/sessions/" + s).session(partner.http())).andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises", hasSize(2)))
                .andExpect(jsonPath("$.exercises[0].exercise.id").value("dumbbell-bench-press"))
                .andExpect(jsonPath("$.exercises[0].logged[0].reps").value(10))
                .andExpect(jsonPath("$.exercises[1].exercise.id").value(second))
                .andExpect(jsonPath("$.exercises[1].logged[0].reps").value(9));
    }

    @Test
    void aFinishedWorkoutSaysWhatItCameToAndWhatIsNext() throws Exception {
        String program = adoptUpperLower(partner);
        String day = JsonPath.read(program, "$.days[0].id");
        String slot = JsonPath.read(program, "$.days[0].slots[0].id");
        String first = JsonPath.read(start(partner, day, null), "$.id");
        logSet(partner, first, slot, "dumbbell-bench-press", 20, 10);
        // A pair of 20 kg dumbbells, 10 times. Nothing to beat yet.
        postJson(partner, "/api/sessions/" + first + "/finish", null)
                .andExpect(jsonPath("$.totalWeightKg").value(400))
                .andExpect(jsonPath("$.exercises[0].bestSetId").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].next.weightKg").value(20));

        String second = JsonPath.read(start(partner, day, null), "$.id");
        logSet(partner, second, slot, "dumbbell-bench-press", 20, 9);
        String logged = logSet(partner, second, slot, "dumbbell-bench-press", 22, 10);
        String best = JsonPath.read(logged, "$.exercises[0].logged[1].id");
        postJson(partner, "/api/sessions/" + second + "/finish", null)
                .andExpect(jsonPath("$.exercises[0].bestSetId").value(best));
        // The first one is no longer what the next workout builds on.
        mvc.perform(get("/api/sessions/" + first).session(partner.http()))
                .andExpect(jsonPath("$.exercises[0].next").value(nullValue()));
    }

    @Test
    void restTakenAndExerciseSettingsAreKept() throws Exception {
        String program = adoptUpperLower(partner);
        String day = JsonPath.read(program, "$.days[0].id");
        String slot = JsonPath.read(program, "$.days[0].slots[0].id");
        String s = JsonPath.read(start(partner, day, null), "$.id");

        logSet(partner, s, slot, "dumbbell-bench-press", 20, 10);
        postJson(partner, "/api/sessions/" + s + "/sets",
                "{\"slotId\":\"%s\",\"exerciseId\":\"dumbbell-bench-press\",\"weightKg\":21.75,\"reps\":9,\"restSeconds\":125}"
                        .formatted(slot)).andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].logged[0].restSeconds").value(nullValue()))
                .andExpect(jsonPath("$.exercises[0].logged[1].weightKg").value(21.75))
                .andExpect(jsonPath("$.exercises[0].logged[1].restSeconds").value(125))
                .andExpect(jsonPath("$.exercises[0].logged[1].restEstimated").value(false));
        postJson(partner, "/api/sessions/" + s + "/sets",
                "{\"slotId\":\"%s\",\"exerciseId\":\"dumbbell-bench-press\",\"weightKg\":20,\"reps\":9,\"restSeconds\":-1}"
                        .formatted(slot)).andExpect(status().isBadRequest());

        String settings = "/api/sessions/" + s + "/slots/" + slot + "/settings";
        putJson(partner, settings, "{\"restSeconds\":150,\"weightStepKg\":0.5}").andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].restSeconds").value(150))
                .andExpect(jsonPath("$.exercises[0].weightStepKg").value(0.5));
        mvc.perform(get("/api/programs/active").session(partner.http()))
                .andExpect(jsonPath("$.days[0].slots[0].restSeconds").value(150))
                .andExpect(jsonPath("$.days[0].slots[0].weightStepKg").value(0.5));
        putJson(partner, settings, "{\"restSeconds\":90}").andExpect(status().isOk())
                .andExpect(jsonPath("$.exercises[0].restSeconds").value(90))
                .andExpect(jsonPath("$.exercises[0].weightStepKg").value(0.5));
        putJson(bilel, settings, "{\"restSeconds\":60,\"weightStepKg\":5}").andExpect(status().isNotFound());
    }

    // ---- check-ins ----

    @Test
    void checkinTracksSleepCreatineStreakAndLateCaffeine() throws Exception {
        putJson(bilel, "/api/checkins/2026-12-05", "{\"creatine\":true}").andExpect(status().isOk());
        putJson(bilel, "/api/checkins/2026-12-06", "{\"creatine\":true,\"sleepHours\":7.5,\"sleepQuality\":4}")
                .andExpect(jsonPath("$.creatineStreak").value(2))
                .andExpect(jsonPath("$.sleepHours").value(7.5))
                .andExpect(jsonPath("$.caffeineWarning").value(nullValue()));
        putJson(bilel, "/api/checkins/2026-12-06", "{\"creatine\":true,\"caffeineAt\":\"17:30\"}")
                .andExpect(jsonPath("$.caffeineWarning", startsWith("That is less than 8 hours")));
        putJson(bilel, "/api/checkins/2026-12-06", "{\"creatine\":false,\"sleepQuality\":6}")
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/checkins/2026-12-06").session(partner.http()))
                .andExpect(jsonPath("$.creatine").value(false))
                .andExpect(jsonPath("$.sleepHours").value(nullValue()));
    }

    @Test
    void trainingSettingsRoundTrip() throws Exception {
        putJson(bilel, "/api/training/settings",
                "{\"defaultTimeSlot\":\"FASTED_MORNING\",\"bedtime\":\"22:30\",\"takesCreatine\":true,\"usesCaffeine\":true,\"dailyStepTarget\":9000}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultTimeSlot").value("FASTED_MORNING"))
                .andExpect(jsonPath("$.usesCaffeine").value(true));
        mvc.perform(get("/api/training/today").session(bilel.http()))
                .andExpect(jsonPath("$.defaultTimeSlot").value("FASTED_MORNING"))
                .andExpect(jsonPath("$.checkin.stepTarget").value(9000))
                .andExpect(jsonPath("$.program").value(nullValue()));
    }
}
