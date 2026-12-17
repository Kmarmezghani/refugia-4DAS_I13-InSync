package com.awd.animaux.controller;

import com.awd.animaux.dto.*;
import com.awd.animaux.entity.Espece;
import com.awd.animaux.entity.StatutAnimal;
import com.awd.animaux.entity.Taille;
import com.awd.animaux.service.AnimalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Fiches des animaux : liste, détail, création, modification, suppression.
 * Les photos, les statuts et les statistiques ont leur propre contrôleur.
 * Les rôles (PERSONNEL, ADMIN) seront vérifiés à l'étape Keycloak.
 */
@RestController
@RequestMapping("/api/animaux")
@Tag(name = "Animaux", description = "Fiches des animaux du refuge")
public class AnimalController {

    private final AnimalService service;

    public AnimalController(AnimalService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lister et filtrer les animaux (sans filtre de statut, les adoptés sont exclus)")
    public PageResponse<AnimalResume> lister(@RequestParam(required = false) Espece espece,
                                             @RequestParam(required = false) StatutAnimal statut,
                                             @RequestParam(required = false) Taille taille,
                                             @RequestParam(required = false) String q,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "12") int size) {
        return service.lister(espece, statut, taille, q, page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'une fiche avec ses photos (appelé aussi par MS2 à MS6)")
    public AnimalResponse detail(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping
    @Operation(summary = "Créer une fiche (statut DISPONIBLE, publie AnimalCréé)")
    public ResponseEntity<AnimalResponse> creer(@Valid @RequestBody AnimalRequest request) {
        AnimalResponse cree = service.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(cree.id()).toUri();
        return ResponseEntity.created(location).body(cree);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier une fiche, hors statut")
    public AnimalResponse modifier(@PathVariable Long id, @Valid @RequestBody AnimalRequest request) {
        return service.modifier(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Supprimer une fiche saisie par erreur (409 si elle a déjà changé de statut)")
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }
}