# Quickstart / validation

## Requirements
Java 21, Maven 3.9+, Docker with Compose.

## Tests
```bash
mvn verify          # unit + MockMvc (H2) + Testcontainers integration (*IT)
```

## Run
```bash
docker compose up -d --build
```
Swagger UI: http://localhost:8080/swagger-ui.html · OpenAPI: http://localhost:8080/v3/api-docs

## End-to-end scenario
1. `POST /api/v1/auth/token` with `admin`/`admin123` → 200 and `accessToken`.
2. `POST /api/v1/chargers` (ADMIN bearer) → 201, status `AVAILABLE`.
3. Repeat with the same code → 409.
4. Token for `operator`/`operator123`; `POST /api/v1/chargers` → 403.
5. `POST /api/v1/chargers/{id}/sessions` (OPERATOR) → 201; the charger switches to `CHARGING`.
6. Start another session on the same charger → 409.
7. `POST /api/v1/sessions/{sessionId}/complete` with `{"energyKwh": 12.5}` → 200, `durationSeconds` present; charger `AVAILABLE`.
8. `GET /api/v1/chargers/{id}/sessions?page=0&size=10` → page with 1 session.
9. No token → 401; `size=500` → 400.

Contract: [contracts/openapi.yaml](./contracts/openapi.yaml) · Model: [data-model.md](./data-model.md)
