package com.emob.chargers.api.v1.charger;

import com.emob.chargers.application.charger.UpdateChargerCommand;
import com.emob.chargers.domain.model.ChargerStatus;
import com.emob.chargers.domain.model.ConnectorType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Editable charger fields (the code cannot be changed)")
public record UpdateChargerRequest(
        @Schema(description = "Display name", example = "Plaza Norte charger - Level -1")
        @NotBlank(message = "is required") @Size(max = 100, message = "must be at most 100 characters")
        String name,

        @Schema(description = "Location", example = "Av. Américo Vespucio 1737, Huechuraba, parking level -1")
        @NotBlank(message = "is required") @Size(max = 255, message = "must be at most 255 characters")
        String location,

        @Schema(description = "Maximum power in kW", example = "150")
        @NotNull(message = "is required")
        @DecimalMin(value = "0", inclusive = false, message = "must be greater than 0")
        @DecimalMax(value = "1000", message = "must be at most 1000")
        @Digits(integer = 4, fraction = 2, message = "allows at most 2 decimal places")
        BigDecimal powerKw,

        @Schema(description = "Connector type", example = "CCS2")
        @NotNull(message = "is required")
        ConnectorType connectorType,

        @Schema(description = "New status (optional; kept when omitted). Cannot change while the charger is CHARGING.",
                example = "OUT_OF_SERVICE", allowableValues = {"AVAILABLE", "OUT_OF_SERVICE"})
        ChargerStatus status) {

    public UpdateChargerCommand toCommand() {
        return new UpdateChargerCommand(name, location, powerKw, connectorType, status);
    }
}
