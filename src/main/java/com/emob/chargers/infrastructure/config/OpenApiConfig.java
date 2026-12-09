package com.emob.chargers.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    OpenAPI chargersOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FahnLabs EV Chargers API")
                        .version("v1")
                        .description("""
                                Management of electric vehicle charging stations and their charging sessions.

                                **How to try it:**
                                1. `POST /api/v1/auth/token` with `admin`/`admin123` (ADMIN) or `operator`/`operator123` (OPERATOR).
                                2. Copy `accessToken`, click **Authorize** and paste it.
                                3. Call the protected endpoints.

                                Errors follow RFC 9457 (`application/problem+json`)."""))
                .components(new Components().addSecuritySchemes(BEARER, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("JWT obtained from POST /api/v1/auth/token")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
