package com.awd.veterinaire.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class ResponsableSoin {
    private final String compte;

    public ResponsableSoin(@Value("${ms4.mail.compte:}") String compte) {
        this.compte = compte.trim();
    }

    // Seul le compte local explicitement choisi peut déclencher un courriel.
    String courant() {
        if (!compte.isEmpty() && SecurityContextHolder.getContext().getAuthentication()
                instanceof JwtAuthenticationToken auth && auth.isAuthenticated()
                && compte.equals(auth.getToken().getSubject())) {
            return compte;
        }
        return null;
    }
}
