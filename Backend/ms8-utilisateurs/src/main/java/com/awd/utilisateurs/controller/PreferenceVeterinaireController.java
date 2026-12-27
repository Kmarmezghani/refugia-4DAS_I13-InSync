package com.awd.utilisateurs.controller;

import com.awd.utilisateurs.repository.UtilisateurRepository;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** Vérification interne limitée à l'unique compte configuré sur cette installation. */
@Hidden
@RestController
public class PreferenceVeterinaireController {
    private final UtilisateurRepository utilisateurs;
    private final String compte;
    private final String adresse;

    public PreferenceVeterinaireController(UtilisateurRepository utilisateurs,
            @Value("${ms4.mail.compte:}") String compte, @Value("${ms4.mail.adresse:}") String adresse) {
        this.utilisateurs = utilisateurs;
        this.compte = compte.trim();
        this.adresse = adresse.trim();
    }

    @GetMapping("/internal/ms4/preference-email")
    public boolean autorise(@RequestHeader("X-MS4-Account") String id,
                            @RequestHeader("X-MS4-Address") String email) {
        if (compte.isBlank() || adresse.isBlank() || !compte.equals(id) || !adresse.equals(email)) return false;
        return utilisateurs.findByKeycloakId(compte)
                .filter(u -> u.estActif() && adresse.equalsIgnoreCase(u.getEmail()))
                .map(u -> u.getPreferences())
                .map(p -> p.isNotificationsEmail())
                .orElse(false);
    }
}
