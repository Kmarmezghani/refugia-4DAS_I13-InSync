package com.awd.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity serverHttpSecurity) {
        return serverHttpSecurity
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        // Requetes de verification CORS envoyees par le navigateur (React)
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()
                        .pathMatchers("/eureka/**").permitAll()
                        // Pages et documentation Swagger (les routes /api restent protegees)
                        .pathMatchers("/swagger-ui.html", "/swagger-ui/**", "/webjars/**",
                                "/v3/api-docs/**", "/docs/*/v3/api-docs/**").permitAll()
                        // Keycloak : demande de token a travers le Gateway
                        .pathMatchers("/realms/RefugiaKeycloack/protocol/openid-connect/**").permitAll()
                        // Creer un compte : forcement sans etre connecte
                        .pathMatchers(HttpMethod.POST, "/api/utilisateurs/inscription").permitAll()
                        // Consultation publique du refuge (lecture seule)
                        .pathMatchers(HttpMethod.GET, "/api/animaux/statistiques").authenticated()
                        .pathMatchers(HttpMethod.GET, "/api/animaux", "/api/animaux/*",
                                "/api/visites/creneaux", "/api/evenements").permitAll()
                        // Photos des animaux envoyees depuis le PC (MS1) : une balise <img> n'envoie pas de jeton
                        .pathMatchers(HttpMethod.GET, "/api/animaux/photos/fichiers/*").permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()))
                .build();
    }
}