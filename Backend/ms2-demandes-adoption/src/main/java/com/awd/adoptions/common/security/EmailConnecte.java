package com.awd.adoptions.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public final class EmailConnecte {

    private EmailConnecte() { }

    /** Adresse e-mail de la personne connectée (claim "email" du jeton), ou null si absente. */
    public static String de(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jwt) {
            return jwt.getToken().getClaimAsString("email");
        }
        return null;
    }
}