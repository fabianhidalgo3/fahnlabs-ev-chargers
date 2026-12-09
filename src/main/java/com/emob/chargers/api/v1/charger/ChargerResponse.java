package com.emob.chargers.api.v1.charger;

import com.emob.chargers.domain.model.Charger;
import com.emob.chargers.domain.model.ChargerStatus;
import com.emob.chargers.domain.model.ConnectorType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Charger")
public record ChargerResponse(
        @Schema(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID id,
        @Schema(example = "CHG-001") String code,
        @Schema(example = "Plaza Norte charger") String name,
        @Schema(example = "Av. Américo Vespucio 1737, Huechuraba") String location,
        @Schema(example = "50.00") BigDecimal powerKw,
        @Schema(example = "CCS2") ConnectorType connectorType,
        @Schema(example = "AVAILABLE") ChargerStatus status,
        @Schema(example = "2026-12-09T14:30:00Z") Instant createdAt,
        @Schema(example = "2026-12-09T14:30:00Z") Instant updatedAt) {

    public static ChargerResponse from(Charger c) {
        return new ChargerResponse(c.getId(), c.getCode(), c.getName(), c.getLocation(), c.getPowerKw(),
                c.getConnectorType(), c.getStatus(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
