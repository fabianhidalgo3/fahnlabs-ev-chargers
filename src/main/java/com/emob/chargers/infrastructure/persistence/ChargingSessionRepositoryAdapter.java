package com.emob.chargers.infrastructure.persistence;

import com.emob.chargers.domain.model.ChargingSession;
import com.emob.chargers.domain.repository.ChargingSessionRepository;
import com.emob.chargers.domain.shared.PageQuery;
import com.emob.chargers.domain.shared.PageResult;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class ChargingSessionRepositoryAdapter implements ChargingSessionRepository {

    private final ChargingSessionJpaRepository jpa;

    ChargingSessionRepositoryAdapter(ChargingSessionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public ChargingSession save(ChargingSession session) {
        return PersistenceMapper.toDomain(jpa.save(PersistenceMapper.toEntity(session)));
    }

    @Override
    public Optional<ChargingSession> findById(UUID id) {
        return jpa.findById(id).map(PersistenceMapper::toDomain);
    }

    @Override
    public PageResult<ChargingSession> findByCharger(UUID chargerId, PageQuery q) {
        var pageable = PageRequest.of(q.page(), q.size(), Sort.by(Sort.Direction.DESC, "startedAt"));
        return PersistenceMapper.toPageResult(jpa.findByChargerId(chargerId, pageable), PersistenceMapper::toDomain);
    }
}
