package com.campuscourier.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Titles the Swagger UI page and declares bearer-token auth.
 *
 * HOW TO CALL SECURED ENDPOINTS FROM SWAGGER UI:
 * 1. POST /api/auth/register (or /login) — copy "accessToken".
 * 2. Click "Authorize" (top right), paste ONLY the token, OK.
 * 3. Every further request carries "Authorization: Bearer &lt;token&gt;".
 */
@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI campusCourierApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Campus Courier API")
                        .version("1.0.0")
                        .description("Register parcels, assign dispatch, calculate fees and track deliveries. "
                                + "Most endpoints need a JWT: register/login first, then Authorize with the access token."))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH))
                .components(new Components().addSecuritySchemes(BEARER_AUTH,
                        new SecurityScheme()
                                .name(BEARER_AUTH)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
