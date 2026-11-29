package com.campuscourier.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Lets the React frontend (running on another port) call this API
 * from the browser. Without this, browsers block the requests (CORS).
 * One global rule for /api/** covers every controller, so individual
 * controllers stay free of CORS annotations.
 *
 * Origins come from CORS_ALLOWED_ORIGINS (comma-separated) so production
 * can lock this down without a code change:
 *   CORS_ALLOWED_ORIGINS=https://courier.example.com
 * The default covers local Vite (5173) and Create-React-App (3000).
 *
 * NOTE: explicit origins only — never "*" — and no allowCredentials flag:
 * the API uses Authorization-header JWTs (not cookies), so browsers send
 * everything needed with plain CORS headers.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String[] allowedOrigins;

    public WebConfig(
            @Value("${CORS_ALLOWED_ORIGINS:http://localhost:3000,http://localhost:5173}")
            String allowedOrigins) {
        this.allowedOrigins = allowedOrigins.split("\\s*,\\s*");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOrigins(allowedOrigins)
                .allowedMethods("GET", "POST", "PATCH", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "Authorization")
                .maxAge(3600);
    }
}
