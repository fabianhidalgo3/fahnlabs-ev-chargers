package com.emob.chargers.domain.repository;

import com.emob.chargers.domain.model.ChargingSession;
import com.emob.chargers.domain.shared.PageQuery;
import com.emob.chargers.domain.shared.PageResult;

import java.util.Optional;
import java.util.UUID;

/** Charging session persistence port. */
public interface ChargingSessionRepository {

    ChargingSession save(ChargingSession session);

    Optional<ChargingSession> findById(UUID id);

    /** Session history of a charger, from the most recent to the oldest. */
    PageResult<ChargingSession> findByCharger(UUID chargerId, PageQuery pageQuery);
}
