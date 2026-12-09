package com.emob.chargers.application.charger;

import com.emob.chargers.domain.model.ChargerStatus;
import com.emob.chargers.domain.model.ConnectorType;

import java.math.BigDecimal;

public record CreateChargerCommand(String code, String name, String location, BigDecimal powerKw,
                                   ConnectorType connectorType, ChargerStatus status) {
}
