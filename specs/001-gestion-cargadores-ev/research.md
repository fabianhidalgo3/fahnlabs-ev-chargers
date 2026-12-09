# Research: Gestión de cargadores EV

## 1. Versión de Spring Boot
- **Decision**: Spring Boot 3.5.16 (última de la línea 3.x).
- **Rationale**: El plan pide Spring Boot 3; 3.5 es la última minor con soporte y compatible con springdoc 2.8.x.
- **Alternatives**: Spring Boot 4.x (fuera de lo pedido; springdoc 3.x).

## 2. Emisión y validación de JWT
- **Decision**: `spring-boot-starter-oauth2-resource-server` con `NimbusJwtEncoder`/`NimbusJwtDecoder` y clave simétrica HS256 (secreto ≥ 256 bits por variable de entorno). Endpoint `POST /api/v1/auth/token` valida usuario/contraseña con `AuthenticationManager` y devuelve el token (claim `roles`). Expiración por defecto 1 h.
- **Rationale**: Usa componentes oficiales de Spring Security, sin librerías extra; la validación de firma/expiración la hace el filtro estándar `BearerTokenAuthenticationFilter`.
- **Alternatives**: jjwt + filtro propio (más código propio que mantener); Keycloak (excesivo para el alcance).

## 3. Usuarios
- **Decision**: `InMemoryUserDetailsManager` con un ADMIN y un OPERADOR configurables (`app.security.users.*`), contraseñas BCrypt.
- **Rationale**: La gestión de usuarios está fuera de alcance (spec, Assumptions).

## 4. Concurrencia al iniciar sesión (FR-009)
- **Decision**: Bloqueo optimista con `@Version` en el cargador: iniciar sesión cambia el estado a CARGANDO y guarda; una petición concurrente falla con `OptimisticLockingFailureException` → 409. Además, el dominio valida el estado antes de cambiarlo.
- **Rationale**: Portable entre H2 y PostgreSQL (un índice único parcial no existe en H2) y suficiente para el volumen esperado.
- **Alternatives**: `SELECT … FOR UPDATE` (bloqueo pesimista); índice único parcial en PostgreSQL.

## 5. Formato de errores
- **Decision**: `ProblemDetail` (RFC 9457) desde `@RestControllerAdvice` que extiende `ResponseEntityExceptionHandler`; propiedad `errors` con `[{field, message}]` en validación. 401/403 de seguridad se escriben con el mismo formato desde `AuthenticationEntryPoint`/`AccessDeniedHandler`.

## 6. Paginación
- **Decision**: Parámetros `page` (≥0, def. 0) y `size` (1–100, def. 20) validados con Bean Validation; respuesta propia `PageResponse{content, page, size, totalElements, totalPages}` para un contrato estable (no serializar `PageImpl`).

## 7. Pruebas
- **Decision**: Surefire ejecuta unitarias y pruebas MockMvc sobre H2 (`MODE=PostgreSQL`, Flyway activo); Failsafe ejecuta `*IT` con Testcontainers `postgres:16-alpine` y `@ServiceConnection`.

## 8. Baja lógica
- **Decision**: Columna `activo` (boolean). Los listados filtran `activo = true`; consultar por id un cargador dado de baja devuelve 404.

## 9. Empaquetado
- **Decision**: Dockerfile multi-stage (`maven:3.9-eclipse-temurin-21` → `eclipse-temurin:21-jre`), usuario no root; docker-compose con `postgres:16-alpine` + healthcheck y la API dependiendo de él.
