package com.awd.dons.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public final class EmailConnecte {

    private EmailConnecte() {
    }

    public static String pour(String utilisateurId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt && auth.getName().equals(utilisateurId)) {
            String email = jwt.getToken().getClaimAsString("email");
            return (email == null || email.isBlank()) ? null : email;
        }
        return null;
    }
}