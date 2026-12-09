package com.emob.chargers.application;

import com.emob.chargers.application.charger.ChargerService;
import com.emob.chargers.application.charger.CreateChargerCommand;
import com.emob.chargers.application.charger.UpdateChargerCommand;
import com.emob.chargers.domain.exception.ConflictException;
import com.emob.chargers.domain.exception.ResourceNotFoundException;
import com.emob.chargers.domain.model.Charger;
import com.emob.chargers.domain.model.ChargerStatus;
import com.emob.chargers.domain.model.ConnectorType;
import com.emob.chargers.domain.repository.ChargerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChargerServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");

    @Mock
    private ChargerRepository repo;

    private ChargerService service;

    @BeforeEach
    void setUp() {
        service = new ChargerService(repo, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Charger existing() {
        return Charger.register("CHG-1", "N", "L", BigDecimal.TEN, ConnectorType.CCS2, null, NOW);
    }

    @Test
    void registerSavesNormalizedData() {
        when(repo.existsByCode("CHG-1")).thenReturn(false);
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Charger c = service.register(new CreateChargerCommand(" CHG-1 ", " Name ", " Location ",
                new BigDecimal("50"), ConnectorType.CCS2, null));

        assertThat(c.getCode()).isEqualTo("CHG-1");
        assertThat(c.getName()).isEqualTo("Name");
        assertThat(c.getStatus()).isEqualTo(ChargerStatus.AVAILABLE);
        assertThat(c.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void registerDuplicateCodeThrowsConflict() {
        when(repo.existsByCode("CHG-1")).thenReturn(true);
        assertThatThrownBy(() -> service.register(new CreateChargerCommand("CHG-1", "N", "L", BigDecimal.TEN,
                ConnectorType.CCS2, null)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("CHG-1");
        verify(repo, never()).save(any());
    }

    @Test
    void getUnknownThrowsNotFound() {
        UUID id = UUID.randomUUID();
        when(repo.findActiveById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.get(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateAppliesChanges() {
        Charger c = existing();
        when(repo.findActiveById(c.getId())).thenReturn(Optional.of(c));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Charger updated = service.update(c.getId(), new UpdateChargerCommand("New", "Other",
                new BigDecimal("150"), ConnectorType.CHADEMO, ChargerStatus.OUT_OF_SERVICE));

        assertThat(updated.getName()).isEqualTo("New");
        assertThat(updated.getPowerKw()).isEqualByComparingTo("150");
        assertThat(updated.getStatus()).isEqualTo(ChargerStatus.OUT_OF_SERVICE);
    }

    @Test
    void decommissionSavesInactive() {
        Charger c = existing();
        when(repo.findActiveById(c.getId())).thenReturn(Optional.of(c));

        service.decommission(c.getId());

        ArgumentCaptor<Charger> captor = ArgumentCaptor.forClass(Charger.class);
        verify(repo).save(captor.capture());
        assertThat(captor.getValue().isActive()).isFalse();
    }
}
