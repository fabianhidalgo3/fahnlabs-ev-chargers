package com.emob.chargers.api;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityTest extends ApiTestSupport {

    @Test
    void noTokenReturns401ProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/chargers"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Bearer"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    void invalidTokenReturns401() throws Exception {
        mvc.perform(get("/api/v1/chargers").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void wrongCredentialsReturn401() throws Exception {
        mvc.perform(post("/api/v1/auth/token").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid username or password"));
    }

    @Test
    void emptyCredentialsReturn400() throws Exception {
        mvc.perform(post("/api/v1/auth/token").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void tokenIncludesRole() throws Exception {
        mvc.perform(post("/api/v1/auth/token").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"operator\",\"password\":\"operator123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.roles[0]").value("OPERATOR"));
    }

    @Test
    void operatorCannotManageChargers() throws Exception {
        String operator = operatorToken();
        String id = createCharger(adminToken());

        mvc.perform(post("/api/v1/chargers").header("Authorization", operator)
                        .contentType(MediaType.APPLICATION_JSON).content(chargerJson(uniqueCode())))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Forbidden"));

        mvc.perform(put("/api/v1/chargers/{id}", id).header("Authorization", operator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"N\",\"location\":\"L\",\"powerKw\":5,\"connectorType\":\"CCS2\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(delete("/api/v1/chargers/{id}", id).header("Authorization", operator))
                .andExpect(status().isForbidden());
    }

    @Test
    void operatorCanQueryChargers() throws Exception {
        String operator = operatorToken();
        String id = createCharger(adminToken());
        mvc.perform(get("/api/v1/chargers").header("Authorization", operator)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/chargers/{id}", id).header("Authorization", operator)).andExpect(status().isOk());
    }

    @Test
    void swaggerIsPublic() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/chargers']").exists())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth").exists());
    }
}
