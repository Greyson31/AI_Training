package com.example.aitraining.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI apiInfo() {
        return new OpenAPI().info(new Info()
                .title("AI Training Backend API")
                .version("v1")
                .description("Endpoints for feature engineering, model training, the model registry, "
                        + "and inference (online + batch). See /swagger-ui.html for an interactive console."));
    }
}
