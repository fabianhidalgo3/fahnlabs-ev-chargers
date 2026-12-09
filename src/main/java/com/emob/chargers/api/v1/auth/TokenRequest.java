package com.emob.chargers.api.v1.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Credentials to obtain an access token")
public record TokenRequest(
        @Schema(description = "Username", example = "admin") @NotBlank(message = "is required") String username,
        @Schema(description = "Password", example = "admin123") @NotBlank(message = "is required") String password) {
}
