package com.awd.animaux.common.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * MS1 refuse tout appel sans token, même s'il ne passe pas par le Gateway.
 * Exceptions : le catalogue public (liste et détail d'un animal), les photos et la documentation.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    public static final String PERSONNEL = "hasAnyRole('PERSONNEL','ADMIN')";
    public static final String ADMIN = "hasRole('ADMIN')";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html",
                                "/actuator/health/**", "/actuator/info", "/error").permitAll()
                        // Les statistiques ne sont pas publiques : règle placée AVANT "/api/animaux/*"
                        .requestMatchers(HttpMethod.GET, "/api/animaux/statistiques").authenticated()
                        // Catalogue public : liste et détail (appelé aussi par MS2 à MS6)
                        .requestMatchers(HttpMethod.GET, "/api/animaux", "/api/animaux/*").permitAll()
                        // Photos envoyées depuis le PC : publiques (une balise <img> n'envoie pas de jeton)
                        .requestMatchers(HttpMethod.GET, "/api/animaux/photos/fichiers/*").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(rolesKeycloak())));
        return http.build();
    }

    /** Keycloak met les rôles dans "realm_access.roles" : on les transforme en ROLE_xxx pour Spring. */
    private JwtAuthenticationConverter rolesKeycloak() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::roles);
        return converter;
    }

    private static Collection<GrantedAuthority> roles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}