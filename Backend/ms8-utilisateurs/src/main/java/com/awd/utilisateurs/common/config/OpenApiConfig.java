package com.awd.utilisateurs.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Même principe que MS1 : "Try it out" passe par la Gateway. */
@Configuration
public class OpenApiConfig {

    @Value("${gateway.url:http://localhost:8085}")
    private String gatewayUrl;

    @Bean
    public OpenAPI utilisateursOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MS8 - Utilisateurs")
                        .description("Profils, préférences et administration des comptes du refuge")
                        .version("1.0"))
                .addServersItem(new Server().url(gatewayUrl).description("API Gateway"));
    }
}