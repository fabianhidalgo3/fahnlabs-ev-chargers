# Implementation Plan: Electric vehicle charging station management

**Branch**: `001-ev-charger-management` | **Date**: 2026-12-09 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-ev-charger-management/spec.md`

## Summary

Versioned REST API (`/api/v1`) to manage electric vehicle chargers and their charging sessions, with role-based access control (ADMIN / OPERATOR) through JWT. Implemented in Java 21 + Spring Boot 3 with a DDD-inspired layered architecture (domain, application, infrastructure, api), JPA persistence on PostgreSQL with Flyway migrations, RFC 9457 errors (`ProblemDetail`) and OpenAPI/Swagger UI documentation with examples.

## Technical Context

**Language/Version**: Java 21 (Temurin)

**Primary Dependencies**: Spring Boot 3.5.16 (web, validation, data-jpa, security, oauth2-resource-server for JWT), Flyway, springdoc-openapi-starter-webmvc-ui 2.8.17

**Storage**: PostgreSQL 16 (runtime, docker-compose); H2 in PostgreSQL mode for fast tests

**Testing**: JUnit 5 + Mockito (unit), Spring MockMvc on H2 (API), Testcontainers + PostgreSQL (integration, `*IT` with Failsafe)

**Target Platform**: Linux container (Docker); deployable to Cloud Run

**Project Type**: web-service (REST API, single Maven project)

**Performance Goals**: history page < 1 s with 10,000 sessions per charger (index `(charger_id, started_at DESC)`)

**Constraints**: at most one session in progress per charger under concurrency; secrets (JWT, passwords, DB) through environment variables

**Scale/Scope**: hundreds of chargers, tens of thousands of sessions; 2 preloaded users

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

`.specify/memory/constitution.md` is still the unratified template, so there are no formal gates. The principles from the user's technical plan are applied as gates:

| Gate | Status |
|------|--------|
| Layers domain / application / infrastructure / api; the domain does not depend on Spring or JPA | ✅ design |
| Every operation documented in OpenAPI with a description and example | ✅ contract |
| Uniform errors with `ProblemDetail` via `@RestControllerAdvice` | ✅ design |
| Unit tests + integration tests against a real PostgreSQL (Testcontainers) | ✅ design |
| API versioned under `/api/v1` | ✅ contract |

Post-design re-check: no violations; Complexity Tracking not required.

## Project Structure

### Documentation (this feature)

```text
specs/001-ev-charger-management/
├── plan.md
├── research.md
├── data-model.md
├── quickstart.md
├── contracts/openapi.yaml
└── tasks.md            # /speckit-tasks
```

### Source Code (repository root)

```text
pom.xml
Dockerfile
docker-compose.yml
src/main/java/com/emob/chargers/
├── ChargersApplication.java
├── domain/
│   ├── model/          # Charger, ChargingSession, ChargerStatus, ConnectorType, SessionStatus
│   ├── exception/      # ResourceNotFoundException, ConflictException, BusinessRuleException
│   ├── repository/     # ports: ChargerRepository, ChargingSessionRepository
│   └── shared/         # PageQuery, PageResult
├── application/
│   ├── charger/        # ChargerService + commands
│   └── session/        # ChargingSessionService
├── infrastructure/
│   ├── persistence/    # JPA entities, Spring Data repos, port adapters, mapper
│   ├── security/       # SecurityConfig, JwtTokenService, preloaded users, 401/403 handler
│   └── config/         # OpenApiConfig, Clock
└── api/
    └── v1/             # controllers, request/response DTOs, GlobalExceptionHandler
src/main/resources/
├── application.yml
└── db/migration/       # V1__initial_schema.sql
src/test/java/com/emob/chargers/
├── domain/             # model unit tests
├── application/        # service unit tests (Mockito)
├── api/                # MockMvc + H2 (test profile)
└── integration/        # *IT with Testcontainers PostgreSQL
```

**Structure Decision**: Single Maven project with packages per layer. The domain is plain Java; the infrastructure implements its ports with JPA (entities kept separate from the domain model and mapped explicitly).

## Complexity Tracking

Not applicable.
