package com.awd.utilisateurs.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.awd.utilisateurs.dto.PreferencesDto;
import com.awd.utilisateurs.service.UtilisateurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/utilisateurs")
@Tag(name = "Préférences", description = "Préférences de notification et de langue (utilisées par MS7)")
public class PreferencesController {

    private final UtilisateurService service;

    public PreferencesController(UtilisateurService service) {
        this.service = service;
    }

    @GetMapping("/{id}/preferences")
    @Operation(summary = "Consulter les préférences d'un utilisateur")
    @PreAuthorize("hasRole('PERSONNEL') or @acces.estMonProfil(#id, authentication)")
    public PreferencesDto preferences(@PathVariable Long id) {
        return service.preferences(id);
    }

    @PutMapping("/{id}/preferences")
    @Operation(summary = "Modifier les préférences (409 si le compte est désactivé)")
    @PreAuthorize("hasRole('PERSONNEL') or @acces.estMonProfil(#id, authentication)")
    public PreferencesDto modifierPreferences(@PathVariable Long id, @Valid @RequestBody PreferencesDto request) {
        return service.modifierPreferences(id, request);
    }
}