package com.emob.chargers.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Base for API tests: full context on H2 with real JWT tokens. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class ApiTestSupport {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    protected String adminToken() throws Exception {
        return token("admin", "admin123");
    }

    protected String operatorToken() throws Exception {
        return token("operator", "operator123");
    }

    protected String token(String username, String password) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"%s\",\"password\":\"%s\"}".formatted(username, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("accessToken").asText();
    }

    protected static String uniqueCode() {
        return "T-" + UUID.randomUUID().toString().substring(0, 8);
    }

    protected static String chargerJson(String code) {
        return """
                {"code":"%s","name":"Test charger","location":"Santiago","powerKw":50,"connectorType":"CCS2"}"""
                .formatted(code);
    }

    /** Creates a charger as ADMIN and returns its id. */
    protected String createCharger(String adminToken) throws Exception {
        String body = mvc.perform(post("/api/v1/chargers")
                        .header("Authorization", adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(chargerJson(uniqueCode())))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asText();
    }

    protected JsonNode read(String body) throws Exception {
        return json.readTree(body);
    }
}
