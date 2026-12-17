package com.awd.utilisateurs.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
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
                .addServersItem(new Server().url(gatewayUrl).description("API Gateway"))
                // Bouton "Authorize" : le token est demande a Keycloak
                .components(new Components().addSecuritySchemes("keycloak", new SecurityScheme()
                        .type(SecurityScheme.Type.OAUTH2)
                        .flows(new OAuthFlows().clientCredentials(new OAuthFlow()
                                .tokenUrl("http://localhost:8180/realms/RefugiaKeycloack/protocol/openid-connect/token")
                                .scopes(new Scopes())))))
                .addSecurityItem(new SecurityRequirement().addList("keycloak"));
    }
}