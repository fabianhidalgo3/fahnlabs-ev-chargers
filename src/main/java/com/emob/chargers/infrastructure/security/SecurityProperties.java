package com.emob.chargers.infrastructure.security;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(@Valid @NotNull Jwt jwt, @Valid @NotEmpty List<User> users) {

    public record Jwt(@NotBlank @Size(min = 32, message = "the JWT secret must be at least 32 characters long") String secret,
                      @NotNull Duration expiration,
                      @NotBlank String issuer) {
    }

    public record User(@NotBlank String username, @NotBlank String password, @NotNull Role role) {
    }

    public enum Role { ADMIN, OPERATOR }
}
