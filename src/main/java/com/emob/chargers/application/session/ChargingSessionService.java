package com.emob.chargers.application.session;

import com.emob.chargers.domain.exception.ResourceNotFoundException;
import com.emob.chargers.domain.model.Charger;
import com.emob.chargers.domain.model.ChargingSession;
import com.emob.chargers.domain.repository.ChargerRepository;
import com.emob.chargers.domain.repository.ChargingSessionRepository;
import com.emob.chargers.domain.shared.PageQuery;
import com.emob.chargers.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/** Charging session use cases. */
@Service
@Transactional
public class ChargingSessionService {

    private final ChargerRepository chargers;
    private final ChargingSessionRepository sessions;
    private final Clock clock;

    public ChargingSessionService(ChargerRepository chargers, ChargingSessionRepository sessions, Clock clock) {
        this.chargers = chargers;
        this.sessions = sessions;
        this.clock = clock;
    }

    /**
     * Starts a session. The charger status change uses optimistic locking: if another request
     * occupied the charger concurrently, persistence fails and a 409 is returned.
     */
    public ChargingSession start(UUID chargerId) {
        Instant now = clock.instant();
        Charger charger = chargers.findActiveById(chargerId)
                .orElseThrow(() -> new ResourceNotFoundException("Charger", chargerId));
        charger.occupy(now);
        chargers.save(charger);
        return sessions.save(ChargingSession.start(chargerId, now));
    }

    public ChargingSession complete(UUID sessionId, BigDecimal energyKwh) {
        Instant now = clock.instant();
        ChargingSession session = findSession(sessionId);
        session.complete(energyKwh, now);
        chargers.findById(session.getChargerId()).ifPresent(charger -> {
            charger.release(now);
            chargers.save(charger);
        });
        return sessions.save(session);
    }

    @Transactional(readOnly = true)
    public ChargingSession get(UUID sessionId) {
        return findSession(sessionId);
    }

    @Transactional(readOnly = true)
    public PageResult<ChargingSession> history(UUID chargerId, PageQuery pageQuery) {
        if (chargers.findActiveById(chargerId).isEmpty()) {
            throw new ResourceNotFoundException("Charger", chargerId);
        }
        return sessions.findByCharger(chargerId, pageQuery);
    }

    private ChargingSession findSession(UUID sessionId) {
        return sessions.findById(sessionId)
                .orElseThrow(() -> new ResourceNotFoundException("Charging session", sessionId));
    }
}
