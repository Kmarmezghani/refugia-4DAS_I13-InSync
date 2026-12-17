package com.awd.visites.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * Lit l'e-mail du compte connecte (claim "email" du token Keycloak), pour le garder avec la visite
 * ou l'inscription : MS7 en a besoin pour ecrire a la personne, meme longtemps apres, meme si c'est
 * le personnel qui agit. L'e-mail n'est donne que si la personne connectee EST l'utilisateur concerne.
 */
public final class EmailConnecte {

    private EmailConnecte() {
    }

    /** E-mail du compte connecte si c'est bien utilisateurId, sinon null. */
    public static String pour(String utilisateurId) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt && auth.getName().equals(utilisateurId)) {
            String email = jwt.getToken().getClaimAsString("email");
            return (email == null || email.isBlank()) ? null : email;
        }
        return null;
    }
}
