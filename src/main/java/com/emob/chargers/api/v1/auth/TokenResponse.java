package com.emob.chargers.api.v1.auth;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Issued JWT")
public record TokenResponse(
        @Schema(description = "JWT for the Authorization header", example = "eyJhbGciOiJIUzI1NiJ9.eyJpc3MiOi...") String accessToken,
        @Schema(description = "Token type", example = "Bearer") String tokenType,
        @Schema(description = "Seconds until expiration", example = "3600") long expiresIn,
        @Schema(description = "User roles", example = "[\"ADMIN\"]") List<String> roles) {
}
