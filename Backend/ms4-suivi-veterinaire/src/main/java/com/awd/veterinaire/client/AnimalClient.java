package com.awd.veterinaire.client;

import feign.RequestInterceptor;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms1-animaux", url = "${ms4.ms1.base-url}", configuration = AnimalClient.Jeton.class)
public interface AnimalClient {

    @GetMapping("/api/animaux/{id}")
    Animal lire(@PathVariable("id") Long id);

    record Animal(Long id) {}

    // Configuration limitée à ce client pour éviter de transmettre le JWT à un autre service.
    class Jeton {
        @Bean
        RequestInterceptor transmettreJeton() {
            return requete -> {
                if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jwt) {
                    requete.header(HttpHeaders.AUTHORIZATION, "Bearer " + jwt.getToken().getTokenValue());
                }
            };
        }
    }
}
