package com.emob.chargers.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface ChargerJpaRepository extends JpaRepository<ChargerEntity, UUID> {

    Optional<ChargerEntity> findByIdAndActiveTrue(UUID id);

    boolean existsByCode(String code);

    Page<ChargerEntity> findByActiveTrue(Pageable pageable);
}
