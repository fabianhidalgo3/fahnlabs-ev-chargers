package com.emob.chargers.application;

import com.emob.chargers.application.session.ChargingSessionService;
import com.emob.chargers.domain.exception.ConflictException;
import com.emob.chargers.domain.exception.ResourceNotFoundException;
import com.emob.chargers.domain.model.Charger;
import com.emob.chargers.domain.model.ChargerStatus;
import com.emob.chargers.domain.model.ChargingSession;
import com.emob.chargers.domain.model.ConnectorType;
import com.emob.chargers.domain.model.SessionStatus;
import com.emob.chargers.domain.repository.ChargerRepository;
import com.emob.chargers.domain.repository.ChargingSessionRepository;
import com.emob.chargers.domain.shared.PageQuery;
import com.emob.chargers.domain.shared.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChargingSessionServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");

    @Mock
    private ChargerRepository chargers;
    @Mock
    private ChargingSessionRepository sessions;

    private ChargingSessionService service;

    @BeforeEach
    void setUp() {
        service = new ChargingSessionService(chargers, sessions, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Charger charger(ChargerStatus status) {
        return Charger.register("CHG-1", "N", "L", BigDecimal.TEN, ConnectorType.CCS2, status, NOW);
    }

    @Test
    void startOccupiesChargerAndCreatesSession() {
        Charger c = charger(null);
        when(chargers.findActiveById(c.getId())).thenReturn(Optional.of(c));
        when(sessions.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ChargingSession s = service.start(c.getId());

        assertThat(s.getStatus()).isEqualTo(SessionStatus.IN_PROGRESS);
        assertThat(s.getChargerId()).isEqualTo(c.getId());
        assertThat(c.getStatus()).isEqualTo(ChargerStatus.CHARGING);
        verify(chargers).save(c);
    }

    @Test
    void startOnUnavailableChargerThrowsConflict() {
        Charger c = charger(ChargerStatus.OUT_OF_SERVICE);
        when(chargers.findActiveById(c.getId())).thenReturn(Optional.of(c));

        assertThatThrownBy(() -> service.start(c.getId())).isInstanceOf(ConflictException.class);
        verify(sessions, never()).save(any());
    }

    @Test
    void startOnUnknownChargerThrowsNotFound() {
        UUID id = UUID.randomUUID();
        when(chargers.findActiveById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.start(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void completeReleasesCharger() {
        Charger c = charger(null);
        c.occupy(NOW.minusSeconds(600));
        ChargingSession s = ChargingSession.start(c.getId(), NOW.minusSeconds(600));
        when(sessions.findById(s.getId())).thenReturn(Optional.of(s));
        when(chargers.findById(c.getId())).thenReturn(Optional.of(c));
        when(sessions.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ChargingSession completed = service.complete(s.getId(), new BigDecimal("8.5"));

        assertThat(completed.getStatus()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(completed.getDurationSeconds()).isEqualTo(600L);
        assertThat(c.getStatus()).isEqualTo(ChargerStatus.AVAILABLE);
        verify(chargers).save(c);
    }

    @Test
    void historyOfUnknownChargerThrowsNotFound() {
        UUID id = UUID.randomUUID();
        when(chargers.findActiveById(id)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.history(id, new PageQuery(0, 10)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void historyDelegatesToRepository() {
        Charger c = charger(null);
        var page = new PageResult<ChargingSession>(List.of(), 0, 10, 0);
        when(chargers.findActiveById(c.getId())).thenReturn(Optional.of(c));
        when(sessions.findByCharger(c.getId(), new PageQuery(0, 10))).thenReturn(page);

        assertThat(service.history(c.getId(), new PageQuery(0, 10))).isSameAs(page);
    }
}
