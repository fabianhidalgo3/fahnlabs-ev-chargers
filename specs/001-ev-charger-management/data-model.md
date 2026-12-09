# Data Model

## Charger (`charger`)

| Field | Type | Rules |
|-------|------|-------|
| id | UUID | PK, generated |
| code | varchar(50) | unique, `^[A-Za-z0-9-]+$`, immutable |
| name | varchar(100) | not empty |
| location | varchar(255) | not empty |
| power_kw | numeric(7,2) | > 0 and ≤ 1000 |
| connector_type | varchar(20) | TYPE_1, TYPE_2, CCS1, CCS2, CHADEMO, GBT, NACS |
| status | varchar(20) | AVAILABLE, CHARGING, OUT_OF_SERVICE |
| active | boolean | true by default; false = decommissioned |
| version | bigint | optimistic locking |
| created_at / updated_at | timestamptz | UTC |

### Status transitions

```text
AVAILABLE --start session--> CHARGING --complete session--> AVAILABLE
AVAILABLE <--ADMIN update--> OUT_OF_SERVICE
CHARGING: cannot switch to OUT_OF_SERVICE nor be decommissioned (409)
ADMIN can never set CHARGING manually (400)
```

## ChargingSession (`charging_session`)

| Field | Type | Rules |
|-------|------|-------|
| id | UUID | PK |
| charger_id | UUID | FK → charger.id |
| status | varchar(20) | IN_PROGRESS, COMPLETED |
| started_at | timestamptz | set on start |
| ended_at | timestamptz | null until completed |
| energy_kwh | numeric(10,3) | ≥ 0; required on completion |
| duration_seconds | bigint | ended_at − started_at |

Index: `(charger_id, started_at DESC)` for the history.

### Transitions

```text
IN_PROGRESS --complete(energyKwh)--> COMPLETED   (completing again → 409)
```

## User (not persisted)

In-memory users: `admin` (ADMIN) and `operator` (OPERATOR); ADMIN includes OPERATOR permissions.
