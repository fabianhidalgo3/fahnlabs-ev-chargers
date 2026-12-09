# FahnLabs EV Chargers

REST API to manage electric vehicle charging stations and their charging sessions, built with **Spec-Driven Development** using [GitHub Spec Kit](https://github.com/github/spec-kit).

**Stack:** Java 21 · Spring Boot 3.5 · Spring Data JPA · PostgreSQL 16 · Flyway · Spring Security + JWT · springdoc-openapi (Swagger UI) · JUnit 5 · Mockito · Testcontainers · Docker

## Spec-Driven Development

The design artifacts live in [`specs/001-ev-charger-management/`](specs/001-ev-charger-management):

| Artifact | Spec Kit command | Content |
|----------|------------------|---------|
| [spec.md](specs/001-ev-charger-management/spec.md) | `/speckit-specify` | What and why: user stories, requirements, success criteria (technology-agnostic) |
| [plan.md](specs/001-ev-charger-management/plan.md), [research.md](specs/001-ev-charger-management/research.md), [data-model.md](specs/001-ev-charger-management/data-model.md), [contracts/](specs/001-ev-charger-management/contracts/openapi.yaml) | `/speckit-plan` | How: stack, decisions, data model, OpenAPI contract |
| [tasks.md](specs/001-ev-charger-management/tasks.md) | `/speckit-tasks` | Tasks ordered by user story |
| Code and tests | `/speckit-implement` | Implementation |

## Architecture

DDD-inspired layers; dependencies point towards the domain:

```text
api (REST, DTOs, ProblemDetail) ──▶ application (use cases) ──▶ domain (model + ports)
                                                                       ▲
                                   infrastructure (JPA, JWT, config) ──┘ implements the ports
```

- **domain**: `Charger` and `ChargingSession` with their rules (status transitions, validations). Plain Java, no Spring or JPA.
- **application**: `ChargerService`, `ChargingSessionService` (transactions, orchestration).
- **infrastructure**: JPA entities kept separate from the domain + adapters, JWT security (HS256), OpenAPI.
- **api**: `/api/v1` controllers, Bean Validation, RFC 9457 errors via `@RestControllerAdvice`.

Concurrency: starting a session uses optimistic locking (`@Version`) on the charger; when several starts hit the same charger at once only one wins and the rest get 409 (verified in `ConcurrentSessionIT`).

## Run

Requirements: Docker with Compose. For development/tests: Java 21 and Maven 3.9+.

```bash
docker compose up -d --build
```

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health: http://localhost:8080/actuator/health

PostgreSQL is exposed on host port `5433` (change it with `DB_PORT`; the API with `API_PORT`).

### Development users

| User | Password | Role | Permissions |
|------|----------|------|-------------|
| `admin` | `admin123` | ADMIN | Everything |
| `operator` | `operator123` | OPERATOR | Query chargers and manage sessions |

Configurable with `ADMIN_USERNAME`, `ADMIN_PASSWORD`, `OPERATOR_USERNAME`, `OPERATOR_PASSWORD`. **In production set `JWT_SECRET`** (≥ 32 characters).

### curl example

```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/auth/token \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","password":"admin123"}' | jq -r .accessToken)

curl -s -X POST http://localhost:8080/api/v1/chargers \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"code":"CHG-001","name":"Plaza Norte charger","location":"Av. Américo Vespucio 1737, Huechuraba","powerKw":50,"connectorType":"CCS2"}'
```

## Endpoints

| Method | Path | Role |
|--------|------|------|
| POST | `/api/v1/auth/token` | public |
| GET | `/api/v1/chargers?page&size` | ADMIN, OPERATOR |
| POST | `/api/v1/chargers` | ADMIN |
| GET | `/api/v1/chargers/{id}` | ADMIN, OPERATOR |
| PUT | `/api/v1/chargers/{id}` | ADMIN |
| DELETE | `/api/v1/chargers/{id}` (soft delete) | ADMIN |
| POST | `/api/v1/chargers/{id}/sessions` | ADMIN, OPERATOR |
| GET | `/api/v1/chargers/{id}/sessions?page&size` | ADMIN, OPERATOR |
| GET | `/api/v1/sessions/{id}` | ADMIN, OPERATOR |
| POST | `/api/v1/sessions/{id}/complete` | ADMIN, OPERATOR |

Errors: `400` invalid data (with an `errors` list), `401` unauthenticated, `403` forbidden, `404` not found, `409` status conflict or duplicate code.

## Production deployment

Runs on `tcgserver` at **https://chargers.fahnlabs.cl** (Swagger UI at `/swagger-ui.html`), behind the shared Caddy of
`/opt/emob` that terminates TLS. Its own PostgreSQL stays on an internal network.

```bash
bash scripts/deploy.sh
```

The script uploads the committed code (`git HEAD`, never uncommitted changes) to `/opt/fahnlabs-ev-chargers/app`,
rebuilds with [`deploy/docker-compose.prod.yml`](deploy/docker-compose.prod.yml), waits for the health check and, the
first time only, appends [`deploy/Caddyfile.chargers`](deploy/Caddyfile.chargers) to the shared Caddyfile (validated
before reloading). On the first run it also creates `/opt/fahnlabs-ev-chargers/.env` with random secrets and passwords
(see [`deploy/.env.example`](deploy/.env.example)); read them with `ssh tcgserver cat /opt/fahnlabs-ev-chargers/.env`.

Requires a DNS `A` record `chargers.fahnlabs.cl → 190.114.254.47` (DNS only) for the HTTPS certificate.

## Tests

```bash
mvn verify
```

- **Unit** (JUnit 5 + Mockito): domain rules and services.
- **API** (MockMvc on H2 in PostgreSQL mode): validation, errors, security, pagination.
- **Integration** (`*IT`, Testcontainers + PostgreSQL 16): full flow and concurrency. Require Docker.
