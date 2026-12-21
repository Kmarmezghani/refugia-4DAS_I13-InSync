package com.awd.utilisateurs.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.awd.utilisateurs.dto.*;
import com.awd.utilisateurs.entity.StatutCompte;
import com.awd.utilisateurs.entity.TypeUtilisateur;
import com.awd.utilisateurs.service.UtilisateurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/utilisateurs")
@Tag(name = "Utilisateurs", description = "Profils des utilisateurs du refuge")
public class UtilisateurController {

    private final UtilisateurService service;

    public UtilisateurController(UtilisateurService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lister les utilisateurs, filtrés par type et/ou statut")
    @PreAuthorize("hasRole('PERSONNEL')")
    public PageResponse<UtilisateurResume> lister(@RequestParam(required = false) TypeUtilisateur type,
                                                  @RequestParam(required = false) StatutCompte statut,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        return service.lister(type, statut, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un profil (appelé aussi par les autres microservices)")
    @PreAuthorize("hasRole('PERSONNEL') or @acces.estMonProfil(#id, authentication)")
    public UtilisateurResponse detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @GetMapping("/keycloak/{keycloakId}")
    @Operation(summary = "Retrouver un profil à partir de l'identifiant Keycloak (sub du jeton)")
    @PreAuthorize("hasRole('PERSONNEL') or #keycloakId == authentication.name")
    public UtilisateurResponse parKeycloakId(@PathVariable String keycloakId) {
        return service.parKeycloakId(keycloakId);
    }

    @PostMapping
    @Operation(summary = "Créer un profil (statut ACTIF ; 409 si l'e-mail ou le compte Keycloak est déjà utilisé)")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UtilisateurResponse> creer(@Valid @RequestBody UtilisateurRequest request) {
        UtilisateurResponse cree = service.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier le profil (nom, e-mail, téléphone, adresse) ; 409 si le compte est désactivé")
    @PreAuthorize("hasRole('PERSONNEL') or @acces.estMonProfil(#id, authentication)")
    public UtilisateurResponse modifierProfil(@PathVariable Long id, @Valid @RequestBody ProfilRequest request) {
        return service.modifierProfil(id, request);
    }
}