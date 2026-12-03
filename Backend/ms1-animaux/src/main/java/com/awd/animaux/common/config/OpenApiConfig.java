package com.awd.animaux.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI animauxOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Refugia · MS1 Animaux")
                        .version("0.1.0"))
                .servers(List.of(new Server().url("/").description("Serveur courant")));
    }
}