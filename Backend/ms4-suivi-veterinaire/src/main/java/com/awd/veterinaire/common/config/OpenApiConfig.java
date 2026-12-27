package com.awd.veterinaire.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Value("${gateway.url:http://localhost:8085}")
    private String gatewayUrl;

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("MS4 - Suivi vétérinaire").version("1.0")
                        .description("Lecture : PERSONNEL ou ADMIN. Écriture : ADMIN ou PERSONNEL "
                                + "membre du groupe Keycloak veterinaire."))
                .servers(List.of(new Server()
                        .url(gatewayUrl)
                        .description("API Gateway")))
                // Bouton "Authorize" : connexion avec nom d'utilisateur et mot de passe
                .components(new Components().addSecuritySchemes("keycloak", new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .flows(new OAuthFlows().password(new OAuthFlow()
                                .tokenUrl(gatewayUrl + "/realms/RefugiaKeycloack/protocol/openid-connect/token")
                                .scopes(new Scopes())))))
                .addSecurityItem(new SecurityRequirement().addList("keycloak"));
    }
}
