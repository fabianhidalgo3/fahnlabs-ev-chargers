package com.emob.chargers.infrastructure.persistence;

import com.emob.chargers.domain.model.SessionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "charging_session")
public class ChargingSessionEntity {

    @Id
    private UUID id;

    @Column(name = "charger_id", nullable = false, updatable = false)
    private UUID chargerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SessionStatus status;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(name = "energy_kwh", precision = 10, scale = 3)
    private BigDecimal energyKwh;

    @Column(name = "duration_seconds")
    private Long durationSeconds;

    protected ChargingSessionEntity() {
    }

    public ChargingSessionEntity(UUID id, UUID chargerId, SessionStatus status, Instant startedAt, Instant endedAt,
                                 BigDecimal energyKwh, Long durationSeconds) {
        this.id = id;
        this.chargerId = chargerId;
        this.status = status;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.energyKwh = energyKwh;
        this.durationSeconds = durationSeconds;
    }

    public UUID getId() { return id; }
    public UUID getChargerId() { return chargerId; }
    public SessionStatus getStatus() { return status; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public BigDecimal getEnergyKwh() { return energyKwh; }
    public Long getDurationSeconds() { return durationSeconds; }
}
