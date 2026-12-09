package com.emob.chargers.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Walks through the quickstart scenario against a real PostgreSQL. */
class EndToEndFlowIT extends PostgresIntegrationTest {

    @Test
    @SuppressWarnings("unchecked")
    void quickstartScenario() {
        var http = client();
        String admin = token("admin", "admin123");
        String operator = token("operator", "operator123");
        Map<String, Object> newCharger = Map.of("code", "IT-001", "name", "Plaza Norte",
                "location", "Huechuraba", "powerKw", 50, "connectorType", "CCS2");

        ResponseEntity<Map> created = http.post().uri("/api/v1/chargers").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).body(newCharger).retrieve().toEntity(Map.class);
        assertThat(created.getStatusCode().value()).isEqualTo(201);
        assertThat(created.getBody()).containsEntry("status", "AVAILABLE");
        String chargerId = (String) created.getBody().get("id");

        assertThat(http.post().uri("/api/v1/chargers").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON).body(newCharger).retrieve().toBodilessEntity()
                .getStatusCode().value()).isEqualTo(409);

        assertThat(http.post().uri("/api/v1/chargers").header("Authorization", operator)
                .contentType(MediaType.APPLICATION_JSON).body(newCharger).retrieve().toBodilessEntity()
                .getStatusCode().value()).isEqualTo(403);

        ResponseEntity<Map> session = http.post().uri("/api/v1/chargers/{id}/sessions", chargerId)
                .header("Authorization", operator).retrieve().toEntity(Map.class);
        assertThat(session.getStatusCode().value()).isEqualTo(201);
        String sessionId = (String) session.getBody().get("id");

        assertThat(http.post().uri("/api/v1/chargers/{id}/sessions", chargerId)
                .header("Authorization", operator).retrieve().toBodilessEntity()
                .getStatusCode().value()).isEqualTo(409);

        ResponseEntity<Map> completed = http.post().uri("/api/v1/sessions/{id}/complete", sessionId)
                .header("Authorization", operator).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("energyKwh", 12.5)).retrieve().toEntity(Map.class);
        assertThat(completed.getStatusCode().value()).isEqualTo(200);
        assertThat(completed.getBody()).containsEntry("status", "COMPLETED");
        assertThat(completed.getBody().get("durationSeconds")).isNotNull();

        Map<String, Object> charger = http.get().uri("/api/v1/chargers/{id}", chargerId)
                .header("Authorization", operator).retrieve().body(Map.class);
        assertThat(charger).containsEntry("status", "AVAILABLE");

        Map<String, Object> history = http.get().uri("/api/v1/chargers/{id}/sessions?page=0&size=10", chargerId)
                .header("Authorization", operator).retrieve().body(Map.class);
        assertThat(history).containsEntry("totalElements", 1);

        assertThat(http.get().uri("/api/v1/chargers").retrieve().toBodilessEntity()
                .getStatusCode().value()).isEqualTo(401);
        assertThat(http.get().uri("/api/v1/chargers/{id}/sessions?size=500", chargerId)
                .header("Authorization", operator).retrieve().toBodilessEntity()
                .getStatusCode().value()).isEqualTo(400);
    }
}
