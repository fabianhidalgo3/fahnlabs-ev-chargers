package com.emob.chargers.domain;

import com.emob.chargers.domain.exception.BusinessRuleException;
import com.emob.chargers.domain.exception.ConflictException;
import com.emob.chargers.domain.model.Charger;
import com.emob.chargers.domain.model.ChargerStatus;
import com.emob.chargers.domain.model.ConnectorType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChargerTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");

    private Charger newCharger(ChargerStatus status) {
        return Charger.register("CHG-1", "Name", "Location", new BigDecimal("50"), ConnectorType.CCS2, status, NOW);
    }

    @Test
    void registerWithoutStatusIsAvailableAndActive() {
        Charger c = newCharger(null);
        assertThat(c.getStatus()).isEqualTo(ChargerStatus.AVAILABLE);
        assertThat(c.isActive()).isTrue();
        assertThat(c.getId()).isNotNull();
        assertThat(c.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void cannotRegisterAsCharging() {
        assertThatThrownBy(() -> newCharger(ChargerStatus.CHARGING))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("CHARGING");
    }

    @Test
    void outOfRangePowerIsRejected() {
        assertThatThrownBy(() -> Charger.register("C", "N", "L", BigDecimal.ZERO, ConnectorType.TYPE_2, null, NOW))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> Charger.register("C", "N", "L", new BigDecimal("1000.01"), ConnectorType.TYPE_2, null, NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void occupyAndReleaseChangeStatus() {
        Charger c = newCharger(null);
        c.occupy(NOW);
        assertThat(c.getStatus()).isEqualTo(ChargerStatus.CHARGING);
        c.release(NOW);
        assertThat(c.getStatus()).isEqualTo(ChargerStatus.AVAILABLE);
    }

    @Test
    void cannotOccupyWhenNotAvailable() {
        Charger outOfService = newCharger(ChargerStatus.OUT_OF_SERVICE);
        assertThatThrownBy(() -> outOfService.occupy(NOW))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("is not available");

        Charger busy = newCharger(null);
        busy.occupy(NOW);
        assertThatThrownBy(() -> busy.occupy(NOW)).isInstanceOf(ConflictException.class);
    }

    @Test
    void cannotDecommissionOrChangeStatusWhileCharging() {
        Charger c = newCharger(null);
        c.occupy(NOW);
        assertThatThrownBy(() -> c.decommission(NOW)).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> c.update("N", "L", BigDecimal.TEN, ConnectorType.CCS2,
                ChargerStatus.OUT_OF_SERVICE, NOW)).isInstanceOf(ConflictException.class);
    }

    @Test
    void updateWithoutStatusKeepsCurrentEvenWhileCharging() {
        Charger c = newCharger(null);
        c.occupy(NOW);
        c.update("New", "Other", new BigDecimal("22"), ConnectorType.TYPE_2, null, NOW.plusSeconds(5));
        assertThat(c.getName()).isEqualTo("New");
        assertThat(c.getStatus()).isEqualTo(ChargerStatus.CHARGING);
        assertThat(c.getUpdatedAt()).isEqualTo(NOW.plusSeconds(5));
    }

    @Test
    void cannotSetChargingManually() {
        Charger c = newCharger(null);
        assertThatThrownBy(() -> c.update("N", "L", BigDecimal.TEN, ConnectorType.CCS2, ChargerStatus.CHARGING, NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void decommissionDeactivates() {
        Charger c = newCharger(null);
        c.decommission(NOW);
        assertThat(c.isActive()).isFalse();
    }
}
