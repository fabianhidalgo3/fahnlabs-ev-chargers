---
description: "Task list for feature implementation"
---

# Tasks: Electric vehicle charging station management

**Input**: Design documents from `/specs/001-ev-charger-management/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/openapi.yaml

**Tests**: Requested in the technical plan (JUnit 5 + Mockito, MockMvc/H2, Testcontainers).

## Format: `[ID] [P?] [Story] Description`

Package roots: `src/main/java/com/emob/chargers/` (shortened to `main/`) and `src/test/java/com/emob/chargers/` (shortened to `test/`).

## Phase 1: Setup

- [x] T001 Create `pom.xml` (Spring Boot 3.5.16, Java 21, web, validation, data-jpa, security, oauth2-resource-server, flyway-core + flyway-database-postgresql, postgresql, h2 test, springdoc 2.8.17, testcontainers postgresql/junit-jupiter, failsafe for `*IT`)
- [x] T002 [P] Create `main/ChargersApplication.java`, `src/main/resources/application.yml` (datasource from env, JPA `ddl-auto=validate`, springdoc `/swagger-ui.html`, `app.security.*`) and `src/test/resources/application-test.yml` (H2 `MODE=PostgreSQL`)
- [x] T003 [P] Create `.gitignore`, `.dockerignore`

## Phase 2: Foundational

- [x] T004 Migration `src/main/resources/db/migration/V1__initial_schema.sql` with tables `charger` and `charging_session` per data-model.md (Charger.code unique, Charger.power_kw numeric(7,2), Charger.version, ChargingSession.energy_kwh numeric(10,3), index `(charger_id, started_at DESC)`)
- [x] T005 [P] Domain enums `main/domain/model/{ChargerStatus,ConnectorType,SessionStatus}.java`
- [x] T006 [P] Domain exceptions `main/domain/exception/{ResourceNotFoundException,ConflictException,BusinessRuleException}.java`
- [x] T007 [P] `main/domain/shared/{PageQuery,PageResult}.java`
- [x] T008 `main/api/v1/error/GlobalExceptionHandler.java` (`ProblemDetail`, `errors` field, 400/404/409/500, optimistic lock → 409, unreadable JSON → 400)
- [x] T009 Security: `main/infrastructure/security/{SecurityConfig,JwtTokenService,SecurityProperties,ProblemSecurityHandler}.java` (HS256, `roles` claim, in-memory BCrypt users, ADMIN ⊇ OPERATOR, a single handler for 401/403)
- [x] T010 `main/api/v1/auth/{AuthController,TokenRequest,TokenResponse}.java` → `POST /api/v1/auth/token`
- [x] T011 [P] `main/infrastructure/config/{OpenApiConfig,ClockConfig}.java` (bearer scheme, info)
- [x] T012 [P] `main/api/v1/PageResponse.java`

## Phase 3: US1 - Manage chargers (P1) 🎯 MVP

**Independent Test**: Full charger CRUD by ADMIN.

- [x] T013 [P] [US1] Model `main/domain/model/Charger.java` with rules (Charger.status: CHARGING cannot be set manually, no decommission or OUT_OF_SERVICE while CHARGING; Charger.powerKw > 0 and ≤ 1000)
- [x] T014 [P] [US1] Unit test `test/domain/ChargerTest.java`
- [x] T015 [US1] Port `main/domain/repository/ChargerRepository.java`
- [x] T016 [US1] `main/infrastructure/persistence/{ChargerEntity,ChargerJpaRepository,ChargerRepositoryAdapter}.java` (Charger.version with `@Version`)
- [x] T017 [US1] `main/application/charger/{ChargerService,CreateChargerCommand,UpdateChargerCommand}.java`
- [x] T018 [P] [US1] Mockito unit test `test/application/ChargerServiceTest.java`
- [x] T019 [US1] `main/api/v1/charger/{ChargerController,CreateChargerRequest,UpdateChargerRequest,ChargerResponse}.java` with Bean Validation (Charger.code pattern and length) and OpenAPI annotations with examples
- [x] T020 [US1] MockMvc test `test/api/ChargerControllerTest.java` (201, 400 with `errors`, 404, 409 duplicate, 204 decommission)

## Phase 4: US2 - Charging sessions (P1)

**Independent Test**: start → charger CHARGING → complete with kWh → AVAILABLE.

- [x] T021 [P] [US2] Model `main/domain/model/ChargingSession.java` (ChargingSession.energyKwh ≥ 0, computed duration, completing twice → conflict)
- [x] T022 [P] [US2] Unit test `test/domain/ChargingSessionTest.java`
- [x] T023 [US2] Port `main/domain/repository/ChargingSessionRepository.java` and adapter `main/infrastructure/persistence/{ChargingSessionEntity,ChargingSessionJpaRepository,ChargingSessionRepositoryAdapter}.java`
- [x] T024 [US2] `main/application/session/ChargingSessionService.java` (start, complete, get)
- [x] T025 [P] [US2] Unit test `test/application/ChargingSessionServiceTest.java`
- [x] T026 [US2] `main/api/v1/session/{SessionController,CompleteSessionRequest,SessionResponse}.java` (`POST /chargers/{id}/sessions`, `POST /sessions/{id}/complete`, `GET /sessions/{id}`)
- [x] T027 [US2] MockMvc test `test/api/SessionControllerTest.java` (409 not available, 409 already completed, 400 negative energy)

## Phase 5: US3 - Roles (P1)

**Independent Test**: OPERATOR gets 403 on charger management; no token gets 401.

- [x] T028 [US3] Authorization rules per path/method in `SecurityConfig` (POST/PUT/DELETE chargers → ADMIN)
- [x] T029 [US3] Test `test/api/SecurityTest.java` (401 without token, 401 wrong credentials, 403 OPERATOR, 200 OPERATOR query, ProblemDetail format)

## Phase 6: US4 - Paginated history (P2)

- [x] T030 [US4] Paginated query in port/adapter and `ChargingSessionService.history`
- [x] T031 [US4] `GET /api/v1/chargers/{id}/sessions` with validated `page`/`size` (0..; 1..100)
- [x] T032 [US4] MockMvc pagination test and 400 for `size=500`

## Phase 7: Polish

- [x] T033 [P] Integration `test/integration/EndToEndFlowIT.java` with Testcontainers PostgreSQL (full quickstart flow)
- [x] T034 [P] Integration `test/integration/ConcurrentSessionIT.java` (simultaneous starts → one 201, the rest 409)
- [x] T035 [P] Multi-stage `Dockerfile` and `docker-compose.yml` (postgres:16-alpine + healthcheck, api)
- [x] T036 [P] `README.md` with architecture, how to run, curl examples
- [x] T037 Run `mvn verify` and the quickstart against docker-compose

## Dependencies & Execution Order

- Setup → Foundational → US1 → US2 (needs Charger) → US3 (needs endpoints) → US4 (needs sessions) → Polish.
- Within each story: model and domain tests [P] → repository → service → controller → API tests.

## Parallel Example: US1

```text
T013 Charger.java  |  T014 ChargerTest.java  |  T018 ChargerServiceTest.java
```

## Implementation Strategy

MVP = Phases 1–3 (charger inventory with base security). Then sessions (US2), role hardening (US3), history (US4) and packaging/integration.
