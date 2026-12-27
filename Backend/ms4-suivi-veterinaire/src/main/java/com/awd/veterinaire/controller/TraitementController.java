package com.awd.veterinaire.controller;

import com.awd.veterinaire.common.security.EcritureVeterinaire;
import com.awd.veterinaire.dto.ChangementStatutTraitementRequest;
import com.awd.veterinaire.dto.TraitementRequest;
import com.awd.veterinaire.dto.CorrectionTraitementRequest;
import com.awd.veterinaire.dto.TraitementResponse;
import com.awd.veterinaire.service.TraitementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@PreAuthorize("hasAnyRole('PERSONNEL','ADMIN')")
@ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
@ApiResponse(responseCode = "403", description = "Droits insuffisants", content = @Content)
@RequestMapping("/api/vet")
@RequiredArgsConstructor
@Tag(name = "Traitements")
public class TraitementController {

    private final TraitementService service;

    @Operation(summary = "Corriger les détails d’un traitement")
    @EcritureVeterinaire
    @PutMapping("/treatments/{id}")
    public TraitementResponse corriger(@PathVariable Long id, @Valid @RequestBody CorrectionTraitementRequest request) {
        return service.corriger(id, request);
    }

    @Operation(summary = "Prescrire un traitement")
    @ApiResponse(responseCode = "400", description = "Requête invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @EcritureVeterinaire
    @PostMapping("/treatments")
    @ResponseStatus(HttpStatus.CREATED)
    public TraitementResponse creer(@Valid @RequestBody TraitementRequest request) {
        return service.creer(request);
    }

    @Operation(summary = "Lister les traitements du dossier")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @GetMapping("/records/{id}/treatments")
    public List<TraitementResponse> lister(@PathVariable Long id) {
        return service.lister(id);
    }

    @Operation(summary = "Changer le statut du traitement")
    @ApiResponse(responseCode = "400", description = "Requête invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Transition de statut interdite", content = @Content)
    @EcritureVeterinaire
    @PatchMapping("/treatments/{id}/status")
    public TraitementResponse changerStatut(@PathVariable Long id,
            @Valid @RequestBody ChangementStatutTraitementRequest request) {
        return service.changerStatut(id, request.statut());
    }
}
