# Implementation Plan: Gestión de estaciones de carga de vehículos eléctricos

**Branch**: `001-gestion-cargadores-ev` | **Date**: 2026-12-09 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-gestion-cargadores-ev/spec.md`

## Summary

API REST versionada (`/api/v1`) para gestionar cargadores de vehículos eléctricos y sus sesiones de carga, con control de acceso por roles (ADMIN / OPERADOR) mediante JWT. Se implementa en Java 21 + Spring Boot 3 con arquitectura por capas de inspiración DDD (domain, application, infrastructure, api), persistencia JPA sobre PostgreSQL con migraciones Flyway, errores RFC 9457 (`ProblemDetail`) y documentación OpenAPI/Swagger UI con ejemplos.

## Technical Context

**Language/Version**: Java 21 (Temurin)

**Primary Dependencies**: Spring Boot 3.5.16 (web, validation, data-jpa, security, oauth2-resource-server para JWT), Flyway, springdoc-openapi-starter-webmvc-ui 2.8.17

**Storage**: PostgreSQL 16 (runtime, docker-compose); H2 en modo PostgreSQL para pruebas rápidas

**Testing**: JUnit 5 + Mockito (unitarias), Spring MockMvc sobre H2 (API), Testcontainers + PostgreSQL (integración, `*IT` con Failsafe)

**Target Platform**: Contenedor Linux (Docker); desplegable en Cloud Run

**Project Type**: web-service (API REST, proyecto Maven único)

**Performance Goals**: página de historial < 1 s con 10.000 sesiones por cargador (índice `(cargador_id, inicio DESC)`)

**Constraints**: máximo una sesión en curso por cargador bajo concurrencia; secretos (JWT, contraseñas, BD) por variables de entorno

**Scale/Scope**: cientos de cargadores, decenas de miles de sesiones; 2 usuarios precargados

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

`.specify/memory/constitution.md` sigue siendo la plantilla sin ratificar, por lo que no hay gates formales. Se aplican como gates los principios del plan técnico del usuario:

| Gate | Estado |
|------|--------|
| Capas domain / application / infrastructure / api; el dominio no depende de Spring ni JPA | ✅ diseño |
| Toda operación documentada en OpenAPI con descripción y ejemplo | ✅ contrato |
| Errores uniformes con `ProblemDetail` vía `@RestControllerAdvice` | ✅ diseño |
| Pruebas unitarias + integración con PostgreSQL real (Testcontainers) | ✅ diseño |
| API versionada bajo `/api/v1` | ✅ contrato |

Re-check post-diseño: sin violaciones; no se requiere Complexity Tracking.

## Project Structure

### Documentation (this feature)

```text
specs/001-gestion-cargadores-ev/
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
src/main/java/com/cargadores/
├── CargadoresApplication.java
├── domain/
│   ├── model/          # Cargador, SesionCarga, EstadoCargador, TipoConector, EstadoSesion
│   ├── exception/      # RecursoNoEncontrado, ConflictoNegocio, ...
│   ├── repository/     # puertos: CargadorRepository, SesionCargaRepository
│   └── shared/         # PageQuery, PageResult
├── application/
│   ├── cargador/       # CargadorService + comandos
│   └── sesion/         # SesionCargaService + comandos
├── infrastructure/
│   ├── persistence/    # entidades JPA, Spring Data repos, adaptadores de puertos, mappers
│   ├── security/       # SecurityConfig, JwtTokenService, usuarios precargados, handlers 401/403
│   └── config/         # OpenApiConfig, Clock
└── api/
    └── v1/             # controllers, DTOs request/response, GlobalExceptionHandler
src/main/resources/
├── application.yml
└── db/migration/       # V1__esquema_inicial.sql
src/test/java/com/cargadores/
├── domain/             # unitarias del modelo
├── application/        # unitarias de servicios (Mockito)
├── api/                # MockMvc + H2 (perfil test)
└── integration/        # *IT con Testcontainers PostgreSQL
```

**Structure Decision**: Proyecto Maven único con paquetes por capa. El dominio es Java puro; la infraestructura implementa sus puertos con JPA (entidades separadas del modelo de dominio y mapeadas explícitamente).

## Complexity Tracking

No aplica.
