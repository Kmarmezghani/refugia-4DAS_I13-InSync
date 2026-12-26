package com.awd.dons.controller;

import com.awd.dons.dto.*;
import com.awd.dons.entity.StatutParrainage;
import com.awd.dons.service.ParrainageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/parrainages")
@RequiredArgsConstructor
@Tag(name = "Parrainages")
public class ParrainageController {

    private final ParrainageService parrainageService;

    @PostMapping
    @PreAuthorize("hasAnyRole('CLIENT','PERSONNEL')")
    @Operation(summary = "Créer un parrainage")
    public ResponseEntity<ParrainageResponse> creer(@Valid @RequestBody ParrainageRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(parrainageService.creer(req));
    }

    @GetMapping
    @PreAuthorize("hasRole('PERSONNEL')")
    @Operation(summary = "Lister et filtrer les parrainages")
    public List<ParrainageResponse> rechercher(@RequestParam(required = false) Long animalId,
                                               @RequestParam(required = false) StatutParrainage statut) {
        return parrainageService.rechercher(animalId, statut);
    }

    @GetMapping("/mes-parrainages")
    @PreAuthorize("hasAnyRole('CLIENT','PERSONNEL')")
    @Operation(summary = "Les parrainages de l'utilisateur connecté")
    public List<ParrainageResponse> mesParrainages(@AuthenticationPrincipal Jwt jwt) {
        return parrainageService.mesParrainages(jwt.getSubject());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT','PERSONNEL')")
    @Operation(summary = "Détail d'un parrainage")
    public ParrainageResponse getById(@PathVariable String id) {
        return parrainageService.getById(id);
    }

    @PatchMapping("/{id}/statut")
    @PreAuthorize("hasRole('PERSONNEL')")
    @Operation(summary = "Suspendre, reprendre ou terminer un parrainage")
    public ParrainageResponse changerStatut(@PathVariable String id, @Valid @RequestBody ChangementStatutRequest req) {
        return parrainageService.changerStatut(id, req);
    }

    @PostMapping("/{id}/paiements")
    @PreAuthorize("hasAnyRole('CLIENT','PERSONNEL')")
    @Operation(summary = "Enregistrer le paiement du mois (génère un reçu)")
    public ResponseEntity<PaiementResponse> payer(@PathVariable String id, @Valid @RequestBody PaiementParrainageRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(parrainageService.payerMois(id, req));
    }

    @GetMapping("/{id}/paiements")
    @PreAuthorize("hasAnyRole('CLIENT','PERSONNEL')")
    @Operation(summary = "Lister les paiements d'un parrainage")
    public List<PaiementResponse> paiements(@PathVariable String id) {
        return parrainageService.paiements(id);
    }
}