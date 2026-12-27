package com.awd.dons.service;

import com.awd.dons.client.UtilisateurClient;
import com.awd.dons.common.exception.ConflictException;
import com.awd.dons.common.exception.ResourceNotFoundException;
import com.awd.dons.dto.UtilisateurDTO;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class UtilisateurVerifier {

    private final UtilisateurClient utilisateurClient;

    public UtilisateurDTO verifierDonateur(Object donateurId) {
        UtilisateurDTO utilisateur;
        try {
            utilisateur = utilisateurClient.findById(String.valueOf(donateurId));
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Utilisateur " + donateurId + " introuvable dans MS8");
        }

        if (!"DONATEUR".equals(utilisateur.type())) {
            throw new ConflictException("L'utilisateur " + donateurId + " n'est pas un donateur");
        }
        if (!"ACTIF".equals(utilisateur.statut())) {
            throw new ConflictException("Le compte de l'utilisateur " + donateurId + " n'est pas actif");
        }
        return utilisateur;
    }
}