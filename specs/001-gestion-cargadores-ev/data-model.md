# Data Model

## Cargador (`cargador`)

| Campo | Tipo | Reglas |
|-------|------|--------|
| id | UUID | PK, generado |
| codigo | varchar(50) | único, `^[A-Za-z0-9-]+$`, inmutable |
| nombre | varchar(100) | no vacío |
| ubicacion | varchar(255) | no vacío |
| potencia_kw | numeric(7,2) | > 0 y ≤ 1000 |
| tipo_conector | varchar(20) | TIPO_1, TIPO_2, CCS1, CCS2, CHADEMO, GBT, NACS |
| estado | varchar(20) | DISPONIBLE, CARGANDO, FUERA_DE_SERVICIO |
| activo | boolean | true por defecto; false = dado de baja |
| version | bigint | bloqueo optimista |
| creado_en / actualizado_en | timestamptz | UTC |

### Transiciones de estado

```text
DISPONIBLE --iniciar sesión--> CARGANDO --finalizar sesión--> DISPONIBLE
DISPONIBLE <--ADMIN actualiza--> FUERA_DE_SERVICIO
CARGANDO: no se puede pasar a FUERA_DE_SERVICIO ni dar de baja (409)
ADMIN nunca puede fijar CARGANDO manualmente (400)
```

## SesionCarga (`sesion_carga`)

| Campo | Tipo | Reglas |
|-------|------|--------|
| id | UUID | PK |
| cargador_id | UUID | FK → cargador.id |
| estado | varchar(20) | EN_CURSO, FINALIZADA |
| inicio | timestamptz | asignado al iniciar |
| fin | timestamptz | null hasta finalizar |
| energia_kwh | numeric(10,3) | ≥ 0; requerido al finalizar |
| duracion_segundos | bigint | fin − inicio |

Índice: `(cargador_id, inicio DESC)` para el historial.

### Transiciones

```text
EN_CURSO --finalizar(energiaKwh)--> FINALIZADA   (finalizar otra vez → 409)
```

## Usuario (no persistido)

Usuarios en memoria: `admin` (ADMIN) y `operador` (OPERADOR); ADMIN incluye permisos de OPERADOR.
