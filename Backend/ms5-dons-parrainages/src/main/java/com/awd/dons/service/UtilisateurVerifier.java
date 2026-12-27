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

    // Tout utilisateur de ms8 qui existe et dont le compte est actif peut faire un don ou un parrainage.
    public UtilisateurDTO verifierDonateur(Object donateurId) {
        UtilisateurDTO utilisateur;
        try {
            utilisateur = utilisateurClient.findById(String.valueOf(donateurId));
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Ce compte est introuvable");
        }

        if (!"ACTIF".equals(utilisateur.statut())) {
            throw new ConflictException("Ce compte n'est pas actif");
        }
        return utilisateur;
    }
}