package com.trackflow.bff.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Provides the OpenAPI baseline for BFF endpoints.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bffOpenApi() {
        return new OpenAPI().info(new Info()
                .title("TrackFlow BFF API")
                .version("v1")
                .description("Frontend-facing API for TrackFlow MVP."));
    }
}

