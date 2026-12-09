# Quickstart / validación

## Requisitos
Java 21, Maven 3.9+, Docker con Compose.

## Pruebas
```bash
mvn verify          # unitarias + MockMvc (H2) + integración Testcontainers (*IT)
```

## Levantar
```bash
docker compose up -d --build
```
Swagger UI: http://localhost:8080/swagger-ui.html · OpenAPI: http://localhost:8080/v3/api-docs

## Escenario end-to-end
1. `POST /api/v1/auth/token` con `admin`/`admin123` → 200 y `accessToken`.
2. `POST /api/v1/cargadores` (Bearer ADMIN) → 201, estado `DISPONIBLE`.
3. Repetir con el mismo código → 409.
4. Token de `operador`/`operador123`; `POST /api/v1/cargadores` → 403.
5. `POST /api/v1/cargadores/{id}/sesiones` (OPERADOR) → 201; el cargador pasa a `CARGANDO`.
6. Iniciar otra sesión en el mismo cargador → 409.
7. `POST /api/v1/sesiones/{sesionId}/finalizar` con `{"energiaKwh": 12.5}` → 200, `duracionSegundos` informado; cargador `DISPONIBLE`.
8. `GET /api/v1/cargadores/{id}/sesiones?page=0&size=10` → página con 1 sesión.
9. Sin token → 401; `size=500` → 400.

Contrato: [contracts/openapi.yaml](./contracts/openapi.yaml) · Modelo: [data-model.md](./data-model.md)
