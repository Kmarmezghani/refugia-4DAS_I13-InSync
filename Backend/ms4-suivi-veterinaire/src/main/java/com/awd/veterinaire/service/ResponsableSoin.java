package com.awd.veterinaire.service;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class ResponsableSoin {
    String courant() {
        if (SecurityContextHolder.getContext().getAuthentication()
                instanceof JwtAuthenticationToken auth && auth.isAuthenticated()) {
            return auth.getToken().getSubject();
        }
        return null;
    }
}
