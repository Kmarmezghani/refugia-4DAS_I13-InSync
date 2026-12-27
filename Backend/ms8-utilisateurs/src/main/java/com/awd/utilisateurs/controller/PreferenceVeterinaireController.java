package com.awd.utilisateurs.controller;

import com.awd.utilisateurs.repository.UtilisateurRepository;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** MS7 vérifie la préférence au moment de l'envoi, y compris pour les rappels différés. */
@Hidden
@RestController
public class PreferenceVeterinaireController {
    private final UtilisateurRepository utilisateurs;

    public PreferenceVeterinaireController(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @GetMapping("/internal/ms4/preference-email")
    public ResponseEntity<String> destinataire(@RequestHeader("X-MS4-Account") String id) {
        return utilisateurs.findByKeycloakId(id)
                .filter(u -> u.estActif() && u.getPreferences() != null && u.getPreferences().isNotificationsEmail())
                .map(u -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(u.getEmail()))
                .orElseGet(() -> ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build());
    }
}
