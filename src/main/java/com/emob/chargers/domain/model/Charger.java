package com.emob.chargers.domain.model;

import com.emob.chargers.domain.exception.BusinessRuleException;
import com.emob.chargers.domain.exception.ConflictException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Charger aggregate: a charging point in the network. Owns the status transition rules.
 */
public class Charger {

    public static final BigDecimal MAX_POWER_KW = new BigDecimal("1000");

    private final UUID id;
    private final String code;
    private String name;
    private String location;
    private BigDecimal powerKw;
    private ConnectorType connectorType;
    private ChargerStatus status;
    private boolean active;
    private final Long version;
    private final Instant createdAt;
    private Instant updatedAt;

    private Charger(UUID id, String code, String name, String location, BigDecimal powerKw,
                    ConnectorType connectorType, ChargerStatus status, boolean active, Long version,
                    Instant createdAt, Instant updatedAt) {
        this.id = Objects.requireNonNull(id);
        this.code = Objects.requireNonNull(code);
        this.name = name;
        this.location = location;
        this.powerKw = powerKw;
        this.connectorType = connectorType;
        this.status = status;
        this.active = active;
        this.version = version;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** Registers a new charger. If no initial status is given it starts as AVAILABLE. */
    public static Charger register(String code, String name, String location, BigDecimal powerKw,
                                   ConnectorType connectorType, ChargerStatus initialStatus, Instant now) {
        ChargerStatus status = initialStatus == null ? ChargerStatus.AVAILABLE : initialStatus;
        validateManualStatus(status);
        validatePower(powerKw);
        return new Charger(UUID.randomUUID(), code, name, location, powerKw, connectorType,
                status, true, null, now, now);
    }

    /** Rebuilds a persisted charger (creation rules are not applied). */
    public static Charger reconstitute(UUID id, String code, String name, String location, BigDecimal powerKw,
                                       ConnectorType connectorType, ChargerStatus status, boolean active, Long version,
                                       Instant createdAt, Instant updatedAt) {
        return new Charger(id, code, name, location, powerKw, connectorType, status, active, version,
                createdAt, updatedAt);
    }

    /**
     * Updates the editable fields. {@code newStatus} is optional: when null the current status is kept.
     */
    public void update(String name, String location, BigDecimal powerKw, ConnectorType connectorType,
                       ChargerStatus newStatus, Instant now) {
        validatePower(powerKw);
        if (newStatus != null && newStatus != this.status) {
            validateManualStatus(newStatus);
            if (this.status == ChargerStatus.CHARGING) {
                throw new ConflictException(
                        "Cannot change the status of charger '%s' while it has a charging session in progress"
                                .formatted(code));
            }
            this.status = newStatus;
        }
        this.name = name;
        this.location = location;
        this.powerKw = powerKw;
        this.connectorType = connectorType;
        this.updatedAt = now;
    }

    /** Soft delete: the charger is no longer operational but keeps its history. */
    public void decommission(Instant now) {
        if (status == ChargerStatus.CHARGING) {
            throw new ConflictException(
                    "Cannot decommission charger '%s' while it has a charging session in progress"
                            .formatted(code));
        }
        this.active = false;
        this.updatedAt = now;
    }

    /** Occupies the charger for a new session. Only possible while it is AVAILABLE. */
    public void occupy(Instant now) {
        if (status != ChargerStatus.AVAILABLE) {
            throw new ConflictException(
                    "Charger '%s' is not available to start a session (current status: %s)"
                            .formatted(code, status));
        }
        this.status = ChargerStatus.CHARGING;
        this.updatedAt = now;
    }

    /** Releases the charger when a session ends. */
    public void release(Instant now) {
        if (status == ChargerStatus.CHARGING) {
            this.status = ChargerStatus.AVAILABLE;
            this.updatedAt = now;
        }
    }

    private static void validateManualStatus(ChargerStatus status) {
        if (status == ChargerStatus.CHARGING) {
            throw new BusinessRuleException("status",
                    "The CHARGING status is set by the system when a session starts; use AVAILABLE or OUT_OF_SERVICE");
        }
    }

    private static void validatePower(BigDecimal powerKw) {
        if (powerKw == null || powerKw.signum() <= 0 || powerKw.compareTo(MAX_POWER_KW) > 0) {
            throw new BusinessRuleException("powerKw", "Power must be greater than 0 and at most 1000 kW");
        }
    }

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getLocation() { return location; }
    public BigDecimal getPowerKw() { return powerKw; }
    public ConnectorType getConnectorType() { return connectorType; }
    public ChargerStatus getStatus() { return status; }
    public boolean isActive() { return active; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
