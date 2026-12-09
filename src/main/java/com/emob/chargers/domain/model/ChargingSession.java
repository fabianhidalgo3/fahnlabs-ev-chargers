package com.emob.chargers.domain.model;

import com.emob.chargers.domain.exception.BusinessRuleException;
import com.emob.chargers.domain.exception.ConflictException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** A charging session on a charger. */
public class ChargingSession {

    private final UUID id;
    private final UUID chargerId;
    private SessionStatus status;
    private final Instant startedAt;
    private Instant endedAt;
    private BigDecimal energyKwh;
    private Long durationSeconds;

    private ChargingSession(UUID id, UUID chargerId, SessionStatus status, Instant startedAt, Instant endedAt,
                            BigDecimal energyKwh, Long durationSeconds) {
        this.id = Objects.requireNonNull(id);
        this.chargerId = Objects.requireNonNull(chargerId);
        this.status = status;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.energyKwh = energyKwh;
        this.durationSeconds = durationSeconds;
    }

    public static ChargingSession start(UUID chargerId, Instant now) {
        return new ChargingSession(UUID.randomUUID(), chargerId, SessionStatus.IN_PROGRESS, now, null, null, null);
    }

    public static ChargingSession reconstitute(UUID id, UUID chargerId, SessionStatus status, Instant startedAt,
                                               Instant endedAt, BigDecimal energyKwh, Long durationSeconds) {
        return new ChargingSession(id, chargerId, status, startedAt, endedAt, energyKwh, durationSeconds);
    }

    /** Closes the session, recording the delivered energy and computing the duration. */
    public void complete(BigDecimal energyKwh, Instant now) {
        if (status == SessionStatus.COMPLETED) {
            throw new ConflictException("Session '%s' is already completed".formatted(id));
        }
        if (energyKwh == null || energyKwh.signum() < 0) {
            throw new BusinessRuleException("energyKwh", "Delivered energy is required and must be >= 0 kWh");
        }
        if (energyKwh.stripTrailingZeros().scale() > 3) {
            throw new BusinessRuleException("energyKwh", "Delivered energy allows at most 3 decimal places");
        }
        Instant end = now.isBefore(startedAt) ? startedAt : now;
        this.status = SessionStatus.COMPLETED;
        this.endedAt = end;
        this.energyKwh = energyKwh;
        this.durationSeconds = Duration.between(startedAt, end).getSeconds();
    }

    public UUID getId() { return id; }
    public UUID getChargerId() { return chargerId; }
    public SessionStatus getStatus() { return status; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public BigDecimal getEnergyKwh() { return energyKwh; }
    public Long getDurationSeconds() { return durationSeconds; }
}
