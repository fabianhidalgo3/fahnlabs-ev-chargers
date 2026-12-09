package com.emob.chargers.infrastructure.persistence;

import com.emob.chargers.domain.model.Charger;
import com.emob.chargers.domain.model.ChargingSession;
import com.emob.chargers.domain.shared.PageResult;
import org.springframework.data.domain.Page;

import java.util.function.Function;

/** Explicit mapping between the domain model and the JPA entities. */
final class PersistenceMapper {

    private PersistenceMapper() {
    }

    static ChargerEntity toEntity(Charger c) {
        return new ChargerEntity(c.getId(), c.getCode(), c.getName(), c.getLocation(), c.getPowerKw(),
                c.getConnectorType(), c.getStatus(), c.isActive(), c.getVersion(), c.getCreatedAt(), c.getUpdatedAt());
    }

    static Charger toDomain(ChargerEntity e) {
        return Charger.reconstitute(e.getId(), e.getCode(), e.getName(), e.getLocation(), e.getPowerKw(),
                e.getConnectorType(), e.getStatus(), e.isActive(), e.getVersion(), e.getCreatedAt(), e.getUpdatedAt());
    }

    static ChargingSessionEntity toEntity(ChargingSession s) {
        return new ChargingSessionEntity(s.getId(), s.getChargerId(), s.getStatus(), s.getStartedAt(), s.getEndedAt(),
                s.getEnergyKwh(), s.getDurationSeconds());
    }

    static ChargingSession toDomain(ChargingSessionEntity e) {
        return ChargingSession.reconstitute(e.getId(), e.getChargerId(), e.getStatus(), e.getStartedAt(),
                e.getEndedAt(), e.getEnergyKwh(), e.getDurationSeconds());
    }

    static <E, D> PageResult<D> toPageResult(Page<E> page, Function<E, D> mapper) {
        return new PageResult<>(page.getContent().stream().map(mapper).toList(), page.getNumber(), page.getSize(),
                page.getTotalElements());
    }
}
