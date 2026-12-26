package com.awd.adoptions.client;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** Quand MS2 appelle un autre microservice, il lui transmet le token de l'utilisateur. */
@Configuration
public class FeignTokenConfig {

    @Bean
    public RequestInterceptor transmettreToken() {
        return requete -> {
            if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken jeton) {
                requete.header(HttpHeaders.AUTHORIZATION, "Bearer " + jeton.getToken().getTokenValue());
            }
        };
    }
}
