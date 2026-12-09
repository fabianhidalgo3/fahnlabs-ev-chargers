package com.emob.chargers.api;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SessionControllerTest extends ApiTestSupport {

    private String start(String token, String chargerId) throws Exception {
        String body = mvc.perform(post("/api/v1/chargers/{id}/sessions", chargerId).header("Authorization", token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andReturn().getResponse().getContentAsString();
        return read(body).get("id").asText();
    }

    private void complete(String token, String sessionId, String energy) throws Exception {
        mvc.perform(post("/api/v1/sessions/{id}/complete", sessionId).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"energyKwh\": %s}".formatted(energy)))
                .andExpect(status().isOk());
    }

    @Test
    void fullSessionFlowAsOperator() throws Exception {
        String chargerId = createCharger(adminToken());
        String operator = operatorToken();

        String sessionId = start(operator, chargerId);

        mvc.perform(get("/api/v1/chargers/{id}", chargerId).header("Authorization", operator))
                .andExpect(jsonPath("$.status").value("CHARGING"));

        mvc.perform(post("/api/v1/sessions/{id}/complete", sessionId).header("Authorization", operator)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"energyKwh\": 12.5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.energyKwh").value(12.5))
                .andExpect(jsonPath("$.durationSeconds").isNumber())
                .andExpect(jsonPath("$.endedAt").isNotEmpty());

        mvc.perform(get("/api/v1/chargers/{id}", chargerId).header("Authorization", operator))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        mvc.perform(get("/api/v1/sessions/{id}", sessionId).header("Authorization", operator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chargerId").value(chargerId));
    }

    @Test
    void cannotStartOnBusyCharger() throws Exception {
        String chargerId = createCharger(adminToken());
        String operator = operatorToken();
        start(operator, chargerId);

        mvc.perform(post("/api/v1/chargers/{id}/sessions", chargerId).header("Authorization", operator))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("is not available")));
    }

    @Test
    void cannotStartOnOutOfServiceCharger() throws Exception {
        String admin = adminToken();
        String body = mvc.perform(post("/api/v1/chargers").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"%s","name":"N","location":"L","powerKw":5,"connectorType":"TYPE_2","status":"OUT_OF_SERVICE"}"""
                                .formatted(uniqueCode())))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String id = read(body).get("id").asText();

        mvc.perform(post("/api/v1/chargers/{id}/sessions", id).header("Authorization", operatorToken()))
                .andExpect(status().isConflict());
    }

    @Test
    void cannotDecommissionWithSessionInProgress() throws Exception {
        String admin = adminToken();
        String chargerId = createCharger(admin);
        start(admin, chargerId);

        mvc.perform(delete("/api/v1/chargers/{id}", chargerId).header("Authorization", admin))
                .andExpect(status().isConflict());
    }

    @Test
    void completingTwiceReturns409() throws Exception {
        String operator = operatorToken();
        String sessionId = start(operator, createCharger(adminToken()));
        complete(operator, sessionId, "3");

        mvc.perform(post("/api/v1/sessions/{id}/complete", sessionId).header("Authorization", operator)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"energyKwh\": 3}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("is already completed")));
    }

    @Test
    void invalidEnergyReturns400() throws Exception {
        String operator = operatorToken();
        String sessionId = start(operator, createCharger(adminToken()));

        mvc.perform(post("/api/v1/sessions/{id}/complete", sessionId).header("Authorization", operator)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"energyKwh\": -1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("energyKwh"));

        mvc.perform(post("/api/v1/sessions/{id}/complete", sessionId).header("Authorization", operator)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void historyIsPaginatedMostRecentFirst() throws Exception {
        String operator = operatorToken();
        String chargerId = createCharger(adminToken());
        String latest = null;
        for (int i = 0; i < 5; i++) {
            latest = start(operator, chargerId);
            complete(operator, latest, String.valueOf(i + 1));
            Thread.sleep(5);
        }

        mvc.perform(get("/api/v1/chargers/{id}/sessions", chargerId).param("page", "0").param("size", "2")
                        .header("Authorization", operator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(2))
                .andExpect(jsonPath("$.content[0].id").value(latest))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3));

        mvc.perform(get("/api/v1/chargers/{id}/sessions", chargerId).param("page", "2").param("size", "2")
                        .header("Authorization", operator))
                .andExpect(jsonPath("$.content.length()").value(1));
    }

    @Test
    void emptyHistoryAndInvalidParameters() throws Exception {
        String operator = operatorToken();
        String chargerId = createCharger(adminToken());

        mvc.perform(get("/api/v1/chargers/{id}/sessions", chargerId).header("Authorization", operator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0));

        mvc.perform(get("/api/v1/chargers/{id}/sessions", chargerId).param("size", "500")
                        .header("Authorization", operator))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("size"));

        mvc.perform(get("/api/v1/chargers/{id}/sessions", chargerId).param("page", "-1")
                        .header("Authorization", operator))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("page"));
    }
}
