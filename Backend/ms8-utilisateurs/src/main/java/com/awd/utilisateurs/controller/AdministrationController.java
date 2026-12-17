package com.awd.utilisateurs.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.awd.utilisateurs.dto.*;
import com.awd.utilisateurs.service.UtilisateurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Actions réservées à l'administration (rôle ADMIN obligatoire). */
@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/utilisateurs")
@Tag(name = "Administration", description = "Statut et type des comptes, liaison Keycloak, journal des actions")
public class AdministrationController {

    private final UtilisateurService service;

    public AdministrationController(UtilisateurService service) {
        this.service = service;
    }

    @PatchMapping("/{id}/statut")
    @Operation(summary = "Suspendre, réactiver ou désactiver un compte (409 si transition interdite ou motif manquant)")
    public UtilisateurResponse changerStatut(@PathVariable Long id,
                                             @Valid @RequestBody ChangementStatutCompteRequest request) {
        return service.changerStatut(id, request);
    }

    @PatchMapping("/{id}/type")
    @Operation(summary = "Changer le type d'utilisateur (409 si identique ou compte désactivé)")
    public UtilisateurResponse changerType(@PathVariable Long id, @Valid @RequestBody ChangementTypeRequest request) {
        return service.changerType(id, request);
    }

    @PatchMapping("/{id}/keycloak")
    @Operation(summary = "Relier le profil à un compte Keycloak (409 si déjà relié)")
    public UtilisateurResponse lierKeycloak(@PathVariable Long id, @Valid @RequestBody LiaisonKeycloakRequest request) {
        return service.lierKeycloak(id, request);
    }

    @GetMapping("/{id}/journal")
    @Operation(summary = "Journal des actions d'administration sur le compte")
    public List<ActionResponse> journal(@PathVariable Long id) {
        return service.journal(id);
    }
}