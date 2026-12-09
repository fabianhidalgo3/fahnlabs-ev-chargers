package com.emob.chargers.api.v1.session;

import com.emob.chargers.domain.model.ChargingSession;
import com.emob.chargers.domain.model.SessionStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(description = "Charging session")
public record SessionResponse(
        @Schema(example = "7c9e6679-7425-40de-944b-e07fc1f90ae7") UUID id,
        @Schema(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6") UUID chargerId,
        @Schema(example = "COMPLETED") SessionStatus status,
        @Schema(example = "2026-12-09T14:30:00Z") Instant startedAt,
        @Schema(description = "Null while in progress", example = "2026-12-09T15:12:30Z") Instant endedAt,
        @Schema(description = "Null while in progress", example = "24.750") BigDecimal energyKwh,
        @Schema(description = "Null while in progress", example = "2550") Long durationSeconds) {

    public static SessionResponse from(ChargingSession s) {
        return new SessionResponse(s.getId(), s.getChargerId(), s.getStatus(), s.getStartedAt(), s.getEndedAt(),
                s.getEnergyKwh(), s.getDurationSeconds());
    }
}
