package com.emob.chargers.infrastructure.persistence;

import com.emob.chargers.domain.model.Charger;
import com.emob.chargers.domain.repository.ChargerRepository;
import com.emob.chargers.domain.shared.PageQuery;
import com.emob.chargers.domain.shared.PageResult;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
class ChargerRepositoryAdapter implements ChargerRepository {

    private final ChargerJpaRepository jpa;

    ChargerRepositoryAdapter(ChargerJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Charger save(Charger charger) {
        // saveAndFlush forces the @Version check inside the current transaction.
        return PersistenceMapper.toDomain(jpa.saveAndFlush(PersistenceMapper.toEntity(charger)));
    }

    @Override
    public Optional<Charger> findActiveById(UUID id) {
        return jpa.findByIdAndActiveTrue(id).map(PersistenceMapper::toDomain);
    }

    @Override
    public Optional<Charger> findById(UUID id) {
        return jpa.findById(id).map(PersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByCode(String code) {
        return jpa.existsByCode(code);
    }

    @Override
    public PageResult<Charger> findAllActive(PageQuery q) {
        var pageable = PageRequest.of(q.page(), q.size(), Sort.by("code"));
        return PersistenceMapper.toPageResult(jpa.findByActiveTrue(pageable), PersistenceMapper::toDomain);
    }
}
