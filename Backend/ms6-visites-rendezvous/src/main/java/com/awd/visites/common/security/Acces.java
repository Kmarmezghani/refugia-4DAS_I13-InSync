package com.awd.visites.common.security;

import com.awd.visites.repository.InscriptionRepository;
import com.awd.visites.repository.VisiteRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Regles "chacun ne touche qu'a ses propres visites", utilisees dans @PreAuthorize. */
@Component("acces")
public class Acces {

    private final VisiteRepository visites;
    private final InscriptionRepository inscriptions;

    public Acces(VisiteRepository visites, InscriptionRepository inscriptions) {
        this.visites = visites;
        this.inscriptions = inscriptions;
    }

    /** authentication.getName() est le "sub" du token, c'est-a-dire le keycloakId. */
    public boolean maVisite(Long id, Authentication authentication) {
        return visites.findById(id)
                .map(v -> authentication.getName().equals(v.getVisiteurId()))
                .orElse(false);
    }

    public boolean monInscription(Long id, Authentication authentication) {
        return inscriptions.findById(id)
                .map(i -> authentication.getName().equals(i.getParticipantId()))
                .orElse(false);
    }
}
