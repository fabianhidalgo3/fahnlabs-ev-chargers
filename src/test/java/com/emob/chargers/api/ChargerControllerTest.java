package com.emob.chargers.api;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChargerControllerTest extends ApiTestSupport {

    @Test
    void adminRegistersCharger() throws Exception {
        String code = uniqueCode();
        mvc.perform(post("/api/v1/chargers")
                        .header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(chargerJson(code)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/chargers/")))
                .andExpect(jsonPath("$.code").value(code))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.connectorType").value("CCS2"));
    }

    @Test
    void duplicateCodeReturns409() throws Exception {
        String admin = adminToken();
        String code = uniqueCode();
        mvc.perform(post("/api/v1/chargers").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).content(chargerJson(code)))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/chargers").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(chargerJson(code)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(containsString(code)));
    }

    @Test
    void invalidDataReturns400WithFields() throws Exception {
        mvc.perform(post("/api/v1/chargers").header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"bad code!","name":"","location":"x","powerKw":-5,"connectorType":"CCS2"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Validation failed"))
                .andExpect(jsonPath("$.errors[*].field", hasItem("code")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("name")))
                .andExpect(jsonPath("$.errors[*].field", hasItem("powerKw")));
    }

    @Test
    void unknownConnectorReturns400WithAllowedValues() throws Exception {
        mvc.perform(post("/api/v1/chargers").header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"X-1","name":"N","location":"L","powerKw":5,"connectorType":"USB"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("connectorType")))
                .andExpect(jsonPath("$.detail").value(containsString("CCS2")));
    }

    @Test
    void chargingStatusCannotBeSetManually() throws Exception {
        mvc.perform(post("/api/v1/chargers").header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"%s","name":"N","location":"L","powerKw":5,"connectorType":"CCS2","status":"CHARGING"}"""
                                .formatted(uniqueCode())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("status"));
    }

    @Test
    void getUpdateAndDecommission() throws Exception {
        String admin = adminToken();
        String id = createCharger(admin);

        mvc.perform(get("/api/v1/chargers/{id}", id).header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));

        mvc.perform(put("/api/v1/chargers/{id}", id).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Renamed","location":"Valparaíso","powerKw":150,"connectorType":"CHADEMO","status":"OUT_OF_SERVICE"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.status").value("OUT_OF_SERVICE"))
                .andExpect(jsonPath("$.connectorType").value("CHADEMO"));

        mvc.perform(delete("/api/v1/chargers/{id}", id).header("Authorization", admin))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/chargers/{id}", id).header("Authorization", admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"));

        mvc.perform(get("/api/v1/chargers").param("size", "100").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", not(hasItem(id))));
    }

    @Test
    void listReturnsPage() throws Exception {
        String admin = adminToken();
        createCharger(admin);
        mvc.perform(get("/api/v1/chargers").param("page", "0").param("size", "1").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").isNumber())
                .andExpect(jsonPath("$.totalPages").isNumber());
    }

    @Test
    void unknownIdReturns404AndMalformedIdReturns400() throws Exception {
        String admin = adminToken();
        mvc.perform(get("/api/v1/chargers/{id}", UUID.randomUUID()).header("Authorization", admin))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/chargers/not-a-uuid").header("Authorization", admin))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid parameter"));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mvc.perform(post("/api/v1/chargers").header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON).content("{ not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request"));
    }
}
