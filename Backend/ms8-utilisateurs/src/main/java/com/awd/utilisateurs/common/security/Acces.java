package com.awd.utilisateurs.common.security;

import com.awd.utilisateurs.repository.UtilisateurRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Regles "chacun ne voit que ses propres donnees", utilisees dans @PreAuthorize. */
@Component("acces")
public class Acces {

    private final UtilisateurRepository utilisateurs;

    public Acces(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    /** authentication.getName() est le "sub" du token, c'est-a-dire le keycloakId. */
    public boolean estMonProfil(Long id, Authentication authentication) {
        return utilisateurs.findById(id)
                .map(u -> authentication.getName().equals(u.getKeycloakId()))
                .orElse(false);
    }
}
