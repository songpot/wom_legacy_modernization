package com.cat.wom.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI creditPocOpenApi() {
        String schemeName = "bearerSession";
        return new OpenAPI()
                .info(new Info()
                        .title("WOM Credit Management POC API")
                        .version("v1")
                        .description("""
                                New internal POC contract. This is NOT a legacy WOM API and claims no
                                backward compatibility with legacy endpoints (ADR-015). Mock authentication
                                is POC-only. Business rules stay permissive where unconfirmed.
                                """))
                .components(new Components().addSecuritySchemes(schemeName,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer")
                                .description("Opaque session token from POST /api/v1/auth/login")))
                .addSecurityItem(new SecurityRequirement().addList(schemeName));
    }
}
