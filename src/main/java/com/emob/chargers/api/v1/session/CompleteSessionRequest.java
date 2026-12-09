package com.emob.chargers.api.v1.session;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(description = "Data to close a charging session")
public record CompleteSessionRequest(
        @Schema(description = "Delivered energy in kWh (>= 0, max. 3 decimal places)", example = "24.75")
        @NotNull(message = "is required")
        @DecimalMin(value = "0", message = "must be >= 0")
        @Digits(integer = 7, fraction = 3, message = "allows at most 7 integer digits and 3 decimal places")
        BigDecimal energyKwh) {
}
