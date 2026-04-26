package com.trackflow.backend.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides the OpenAPI baseline for backend endpoints.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI backendOpenApi() {
        return new OpenAPI().info(new Info()
                .title("TrackFlow Backend API")
                .version("v1")
                .description("Internal backend API for TrackFlow MVP."));
    }
}

