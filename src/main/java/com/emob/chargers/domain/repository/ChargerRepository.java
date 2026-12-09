package com.emob.chargers.domain.repository;

import com.emob.chargers.domain.model.Charger;
import com.emob.chargers.domain.shared.PageQuery;
import com.emob.chargers.domain.shared.PageResult;

import java.util.Optional;
import java.util.UUID;

/** Charger persistence port (implemented in infrastructure). */
public interface ChargerRepository {

    Charger save(Charger charger);

    Optional<Charger> findActiveById(UUID id);

    Optional<Charger> findById(UUID id);

    boolean existsByCode(String code);

    PageResult<Charger> findAllActive(PageQuery pageQuery);
}
