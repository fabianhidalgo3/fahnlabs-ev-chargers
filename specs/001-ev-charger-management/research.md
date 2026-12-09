# Research: EV charger management

## 1. Spring Boot version
- **Decision**: Spring Boot 3.5.16 (latest of the 3.x line).
- **Rationale**: The plan asks for Spring Boot 3; 3.5 is the latest supported minor and is compatible with springdoc 2.8.x.
- **Alternatives**: Spring Boot 4.x (outside what was requested; springdoc 3.x).

## 2. JWT issuance and validation
- **Decision**: `spring-boot-starter-oauth2-resource-server` with `NimbusJwtEncoder`/`NimbusJwtDecoder` and an HS256 symmetric key (secret ≥ 256 bits from an environment variable). The `POST /api/v1/auth/token` endpoint validates username/password with `AuthenticationManager` and returns the token (`roles` claim). Default expiration: 1 h.
- **Rationale**: Uses official Spring Security components with no extra libraries; signature/expiration validation is done by the standard `BearerTokenAuthenticationFilter`.
- **Alternatives**: jjwt + a custom filter (more in-house code to maintain); Keycloak (overkill for the scope).

## 3. Users
- **Decision**: `InMemoryUserDetailsManager` with one ADMIN and one OPERATOR, configurable (`app.security.users.*`), BCrypt passwords.
- **Rationale**: User management is out of scope (spec, Assumptions).

## 4. Concurrency when starting a session (FR-009)
- **Decision**: Optimistic locking with `@Version` on the charger: starting a session switches the status to CHARGING and saves; a concurrent request fails with `OptimisticLockingFailureException` → 409. The domain also validates the status before changing it.
- **Rationale**: Portable between H2 and PostgreSQL (H2 has no partial unique index) and enough for the expected volume.
- **Alternatives**: `SELECT … FOR UPDATE` (pessimistic locking); partial unique index in PostgreSQL.

## 5. Error format
- **Decision**: `ProblemDetail` (RFC 9457) from a `@RestControllerAdvice` extending `ResponseEntityExceptionHandler`; an `errors` property with `[{field, message}]` for validation. Security 401/403 responses are written in the same format by a single handler implementing `AuthenticationEntryPoint` and `AccessDeniedHandler`.

## 6. Pagination
- **Decision**: `page` (≥0, default 0) and `size` (1–100, default 20) parameters validated with Bean Validation; a custom `PageResponse{content, page, size, totalElements, totalPages}` response for a stable contract (`PageImpl` is not serialized).

## 7. Tests
- **Decision**: Surefire runs unit tests and MockMvc tests on H2 (`MODE=PostgreSQL`, Flyway enabled); Failsafe runs `*IT` with Testcontainers `postgres:16-alpine` and `@ServiceConnection`.

## 8. Soft delete
- **Decision**: An `active` boolean column. Lists filter on `active = true`; fetching a decommissioned charger by id returns 404.

## 9. Packaging
- **Decision**: Multi-stage Dockerfile (`maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre-alpine`), non-root user; docker-compose with `postgres:16-alpine` + healthcheck and the API depending on it.
