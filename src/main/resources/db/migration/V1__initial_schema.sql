CREATE TABLE charger (
    id              UUID PRIMARY KEY,
    code            VARCHAR(50)   NOT NULL,
    name            VARCHAR(100)  NOT NULL,
    location        VARCHAR(255)  NOT NULL,
    power_kw        NUMERIC(7, 2) NOT NULL CHECK (power_kw > 0 AND power_kw <= 1000),
    connector_type  VARCHAR(20)   NOT NULL,
    status          VARCHAR(20)   NOT NULL,
    active          BOOLEAN       NOT NULL DEFAULT TRUE,
    version         BIGINT        NOT NULL DEFAULT 0,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT uk_charger_code UNIQUE (code)
);

CREATE INDEX idx_charger_active ON charger (active);

CREATE TABLE charging_session (
    id                UUID PRIMARY KEY,
    charger_id        UUID           NOT NULL REFERENCES charger (id),
    status            VARCHAR(20)    NOT NULL,
    started_at        TIMESTAMP WITH TIME ZONE NOT NULL,
    ended_at          TIMESTAMP WITH TIME ZONE,
    energy_kwh        NUMERIC(10, 3) CHECK (energy_kwh >= 0),
    duration_seconds  BIGINT
);

CREATE INDEX idx_session_charger_started_at ON charging_session (charger_id, started_at DESC);
