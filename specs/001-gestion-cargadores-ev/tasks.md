---
description: "Task list for feature implementation"
---

# Tasks: Gestión de estaciones de carga de vehículos eléctricos

**Input**: Design documents from `/specs/001-gestion-cargadores-ev/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/openapi.yaml

**Tests**: Solicitados en el plan técnico (JUnit 5 + Mockito, MockMvc/H2, Testcontainers).

## Format: `[ID] [P?] [Story] Description`

Base de paquetes: `src/main/java/com/cargadores/` (abreviado `main/`) y `src/test/java/com/cargadores/` (abreviado `test/`).

## Phase 1: Setup

- [ ] T001 Crear `pom.xml` (Spring Boot 3.5.16, Java 21, web, validation, data-jpa, security, oauth2-resource-server, flyway-core + flyway-database-postgresql, postgresql, h2 test, springdoc 2.8.17, testcontainers postgresql/junit-jupiter, failsafe para `*IT`)
- [ ] T002 [P] Crear `main/CargadoresApplication.java`, `src/main/resources/application.yml` (datasource por env, JPA `ddl-auto=validate`, springdoc `/swagger-ui.html`, `app.security.*`) y `src/test/resources/application-test.yml` (H2 `MODE=PostgreSQL`)
- [ ] T003 [P] Crear `.gitignore`, `.dockerignore`

## Phase 2: Foundational

- [ ] T004 Migración `src/main/resources/db/migration/V1__esquema_inicial.sql` con tablas `cargador` y `sesion_carga` según data-model.md (Cargador.codigo único, Cargador.potencia_kw numeric(7,2), Cargador.version, SesionCarga.energia_kwh numeric(10,3), índice `(cargador_id, inicio DESC)`)
- [ ] T005 [P] Enums de dominio `main/domain/model/{EstadoCargador,TipoConector,EstadoSesion}.java`
- [ ] T006 [P] Excepciones de dominio `main/domain/exception/{RecursoNoEncontradoException,ConflictoException,ReglaNegocioException}.java`
- [ ] T007 [P] `main/domain/shared/{PageQuery,PageResult}.java`
- [ ] T008 `main/api/v1/error/GlobalExceptionHandler.java` (`ProblemDetail`, campo `errors`, 400/404/409/500, optimistic lock → 409, JSON ilegible → 400)
- [ ] T009 Seguridad: `main/infrastructure/security/{SecurityConfig,JwtTokenService,SecurityProperties,ProblemAuthenticationEntryPoint,ProblemAccessDeniedHandler}.java` (HS256, claim `roles`, usuarios en memoria BCrypt, ADMIN ⊇ OPERADOR)
- [ ] T010 `main/api/v1/auth/{AuthController,TokenRequest,TokenResponse}.java` → `POST /api/v1/auth/token`
- [ ] T011 [P] `main/infrastructure/config/{OpenApiConfig,ClockConfig}.java` (esquema bearer, info, servidores)
- [ ] T012 [P] `main/api/v1/PageResponse.java`

## Phase 3: US1 - Administrar cargadores (P1) 🎯 MVP

**Independent Test**: CRUD completo de cargador por ADMIN.

- [ ] T013 [P] [US1] Modelo `main/domain/model/Cargador.java` con reglas (Cargador.estado: no fijar CARGANDO manualmente, no baja ni FUERA_DE_SERVICIO con CARGANDO; Cargador.potenciaKw > 0 y ≤ 1000)
- [ ] T014 [P] [US1] Prueba unitaria `test/domain/CargadorTest.java`
- [ ] T015 [US1] Puerto `main/domain/repository/CargadorRepository.java`
- [ ] T016 [US1] `main/infrastructure/persistence/{CargadorEntity,CargadorJpaRepository,CargadorRepositoryAdapter}.java` (Cargador.version con `@Version`)
- [ ] T017 [US1] `main/application/cargador/{CargadorService,CrearCargadorCommand,ActualizarCargadorCommand}.java`
- [ ] T018 [P] [US1] Prueba unitaria Mockito `test/application/CargadorServiceTest.java`
- [ ] T019 [US1] `main/api/v1/cargador/{CargadorController,CrearCargadorRequest,ActualizarCargadorRequest,CargadorResponse}.java` con Bean Validation (Cargador.codigo patrón y longitud) y anotaciones OpenAPI con ejemplos
- [ ] T020 [US1] Prueba MockMvc `test/api/CargadorControllerTest.java` (201, 400 con `errors`, 404, 409 duplicado, 204 baja)

## Phase 4: US2 - Sesiones de carga (P1)

**Independent Test**: iniciar → cargador CARGANDO → finalizar con kWh → DISPONIBLE.

- [ ] T021 [P] [US2] Modelo `main/domain/model/SesionCarga.java` (SesionCarga.energiaKwh ≥ 0, duración calculada, finalizar dos veces → conflicto)
- [ ] T022 [P] [US2] Prueba unitaria `test/domain/SesionCargaTest.java`
- [ ] T023 [US2] Puerto `main/domain/repository/SesionCargaRepository.java` y adaptador `main/infrastructure/persistence/{SesionCargaEntity,SesionCargaJpaRepository,SesionCargaRepositoryAdapter}.java`
- [ ] T024 [US2] `main/application/sesion/SesionCargaService.java` (iniciar, finalizar, obtener)
- [ ] T025 [P] [US2] Prueba unitaria `test/application/SesionCargaServiceTest.java`
- [ ] T026 [US2] `main/api/v1/sesion/{SesionController,FinalizarSesionRequest,SesionResponse}.java` (`POST /cargadores/{id}/sesiones`, `POST /sesiones/{id}/finalizar`, `GET /sesiones/{id}`)
- [ ] T027 [US2] Prueba MockMvc `test/api/SesionControllerTest.java` (409 no disponible, 409 ya finalizada, 400 energía negativa)

## Phase 5: US3 - Roles (P1)

**Independent Test**: OPERADOR recibe 403 en gestión de cargadores; sin token 401.

- [ ] T028 [US3] Reglas de autorización por ruta/método en `SecurityConfig` (POST/PUT/DELETE cargadores → ADMIN)
- [ ] T029 [US3] Prueba `test/api/SeguridadTest.java` (401 sin token, 401 credenciales malas, 403 OPERADOR, 200 OPERADOR consulta, formato ProblemDetail)

## Phase 6: US4 - Historial paginado (P2)

- [ ] T030 [US4] Consulta paginada en puerto/adaptador y `SesionCargaService.historial`
- [ ] T031 [US4] `GET /api/v1/cargadores/{id}/sesiones` con `page`/`size` validados (0..; 1..100)
- [ ] T032 [US4] Prueba MockMvc de paginación y 400 por `size=500`

## Phase 7: Polish

- [ ] T033 [P] Integración `test/integration/FlujoCompletoIT.java` con Testcontainers PostgreSQL (flujo quickstart completo)
- [ ] T034 [P] Integración `test/integration/ConcurrenciaSesionIT.java` (dos inicios simultáneos → uno 201, otro 409)
- [ ] T035 [P] `Dockerfile` multi-stage y `docker-compose.yml` (postgres:16-alpine + healthcheck, api)
- [ ] T036 [P] `README.md` con arquitectura, cómo ejecutar, ejemplos curl
- [ ] T037 Ejecutar `mvn verify` y el quickstart contra docker-compose

## Dependencies & Execution Order

- Setup → Foundational → US1 → US2 (necesita Cargador) → US3 (necesita endpoints) → US4 (necesita sesiones) → Polish.
- Dentro de cada historia: modelo y pruebas de dominio [P] → repositorio → servicio → controller → pruebas API.

## Parallel Example: US1

```text
T013 Cargador.java  |  T014 CargadorTest.java  |  T018 CargadorServiceTest.java
```

## Implementation Strategy

MVP = Phase 1–3 (inventario de cargadores con seguridad base). Luego sesiones (US2), endurecer roles (US3), historial (US4) y empaquetado/integración.
