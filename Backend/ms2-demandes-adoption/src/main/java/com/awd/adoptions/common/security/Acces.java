package com.awd.adoptions.common.security;

import com.awd.adoptions.repository.DemandeAdoptionRepository;
import com.awd.adoptions.repository.ProfilCandidatRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Règles "chacun ne touche qu'à ses propres demandes et profils", utilisées dans @PreAuthorize. */
@Component("acces")
public class Acces {

    private final DemandeAdoptionRepository demandes;
    private final ProfilCandidatRepository profils;

    public Acces(DemandeAdoptionRepository demandes, ProfilCandidatRepository profils) {
        this.demandes = demandes;
        this.profils = profils;
    }

    /** authentication.getName() est le "sub" du jeton, c'est-à-dire le keycloakId. */
    public boolean maDemande(Long id, Authentication authentication) {
        return demandes.findById(id)
                .map(d -> authentication.getName().equals(d.getClientId()))
                .orElse(true);   // id inconnu : on laisse passer, le service répond 404
    }

    public boolean monProfil(Long id, Authentication authentication) {
        return profils.findById(id)
                .map(p -> authentication.getName().equals(p.getClientId()))
                .orElse(true);
    }

    /** Pour les URL qui contiennent directement le clientId. */
    public boolean estMoi(String clientId, Authentication authentication) {
        return authentication.getName().equals(clientId);
    }
}