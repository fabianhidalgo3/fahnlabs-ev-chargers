package com.emob.chargers.domain;

import com.emob.chargers.domain.exception.BusinessRuleException;
import com.emob.chargers.domain.exception.ConflictException;
import com.emob.chargers.domain.model.ChargingSession;
import com.emob.chargers.domain.model.SessionStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChargingSessionTest {

    private static final Instant START = Instant.parse("2026-12-09T10:00:00Z");

    @Test
    void startCreatesSessionInProgress() {
        ChargingSession s = ChargingSession.start(UUID.randomUUID(), START);
        assertThat(s.getStatus()).isEqualTo(SessionStatus.IN_PROGRESS);
        assertThat(s.getStartedAt()).isEqualTo(START);
        assertThat(s.getEndedAt()).isNull();
        assertThat(s.getEnergyKwh()).isNull();
    }

    @Test
    void completeRecordsEnergyAndDuration() {
        ChargingSession s = ChargingSession.start(UUID.randomUUID(), START);
        s.complete(new BigDecimal("24.75"), START.plusSeconds(2550));
        assertThat(s.getStatus()).isEqualTo(SessionStatus.COMPLETED);
        assertThat(s.getEnergyKwh()).isEqualByComparingTo("24.75");
        assertThat(s.getDurationSeconds()).isEqualTo(2550L);
        assertThat(s.getEndedAt()).isEqualTo(START.plusSeconds(2550));
    }

    @Test
    void cannotCompleteTwice() {
        ChargingSession s = ChargingSession.start(UUID.randomUUID(), START);
        s.complete(BigDecimal.ONE, START.plusSeconds(60));
        assertThatThrownBy(() -> s.complete(BigDecimal.ONE, START.plusSeconds(120)))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("is already completed");
    }

    @Test
    void invalidEnergyIsRejected() {
        ChargingSession s = ChargingSession.start(UUID.randomUUID(), START);
        assertThatThrownBy(() -> s.complete(null, START)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> s.complete(new BigDecimal("-1"), START)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> s.complete(new BigDecimal("1.2345"), START)).isInstanceOf(BusinessRuleException.class);
        assertThat(s.getStatus()).isEqualTo(SessionStatus.IN_PROGRESS);
    }

    @Test
    void clockSkewDoesNotProduceNegativeDuration() {
        ChargingSession s = ChargingSession.start(UUID.randomUUID(), START);
        s.complete(BigDecimal.ZERO, START.minusSeconds(5));
        assertThat(s.getDurationSeconds()).isZero();
    }
}
