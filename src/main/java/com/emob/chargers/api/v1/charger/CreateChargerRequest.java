package com.emob.chargers.api.v1.charger;

import com.emob.chargers.application.charger.CreateChargerCommand;
import com.emob.chargers.domain.model.ChargerStatus;
import com.emob.chargers.domain.model.ConnectorType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Data to register a charger")
public record CreateChargerRequest(
        @Schema(description = "Unique code (letters, digits and hyphens)", example = "CHG-001")
        @NotBlank(message = "is required")
        @Size(max = 50, message = "must be at most 50 characters")
        @Pattern(regexp = "^[A-Za-z0-9-]+$", message = "may only contain letters, digits and hyphens")
        String code,

        @Schema(description = "Display name", example = "Plaza Norte charger")
        @NotBlank(message = "is required") @Size(max = 100, message = "must be at most 100 characters")
        String name,

        @Schema(description = "Address or location reference", example = "Av. Américo Vespucio 1737, Huechuraba")
        @NotBlank(message = "is required") @Size(max = 255, message = "must be at most 255 characters")
        String location,

        @Schema(description = "Maximum power in kW (0 < power ≤ 1000)", example = "50")
        @NotNull(message = "is required")
        @DecimalMin(value = "0", inclusive = false, message = "must be greater than 0")
        @DecimalMax(value = "1000", message = "must be at most 1000")
        @Digits(integer = 4, fraction = 2, message = "allows at most 2 decimal places")
        BigDecimal powerKw,

        @Schema(description = "Connector type", example = "CCS2")
        @NotNull(message = "is required")
        ConnectorType connectorType,

        @Schema(description = "Initial status (optional, defaults to AVAILABLE). CHARGING is not accepted.",
                example = "AVAILABLE", allowableValues = {"AVAILABLE", "OUT_OF_SERVICE"})
        ChargerStatus status) {

    public CreateChargerCommand toCommand() {
        return new CreateChargerCommand(code, name, location, powerKw, connectorType, status);
    }
}
