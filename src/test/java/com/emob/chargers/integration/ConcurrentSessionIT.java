package com.emob.chargers.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/** FR-009: when several starts hit the same charger at once, only one may succeed. */
class ConcurrentSessionIT extends PostgresIntegrationTest {

    @Test
    @SuppressWarnings("unchecked")
    void onlyOneSessionInProgressPerCharger() throws Exception {
        var http = client();
        String admin = token("admin", "admin123");
        Map<String, Object> created = http.post().uri("/api/v1/chargers").header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("code", "CONC-1", "name", "Concurrency", "location", "Lab",
                        "powerKw", 22, "connectorType", "TYPE_2"))
                .retrieve().body(Map.class);
        String chargerId = (String) created.get("id");

        int attempts = 8;
        CountDownLatch go = new CountDownLatch(1);
        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            tasks.add(() -> {
                go.await();
                return client().post().uri("/api/v1/chargers/{id}/sessions", chargerId)
                        .header("Authorization", admin).retrieve().toBodilessEntity().getStatusCode().value();
            });
        }
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(attempts)) {
            List<Future<Integer>> futures = tasks.stream().map(pool::submit).toList();
            go.countDown();
            for (Future<Integer> f : futures) {
                statuses.add(f.get());
            }
        }

        assertThat(statuses).filteredOn(s -> s == 201).hasSize(1);
        assertThat(statuses).filteredOn(s -> s == 409).hasSize(attempts - 1);

        Map<String, Object> history = http.get().uri("/api/v1/chargers/{id}/sessions", chargerId)
                .header("Authorization", admin).retrieve().body(Map.class);
        assertThat(history).containsEntry("totalElements", 1);
    }
}
