package com.emob.chargers.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ChargingSessionJpaRepository extends JpaRepository<ChargingSessionEntity, UUID> {

    Page<ChargingSessionEntity> findByChargerId(UUID chargerId, Pageable pageable);
}
