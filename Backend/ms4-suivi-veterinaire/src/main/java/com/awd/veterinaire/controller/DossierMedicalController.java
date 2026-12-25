package com.awd.veterinaire.controller;

import com.awd.veterinaire.common.security.EcritureVeterinaire;
import com.awd.veterinaire.dto.DossierMedicalResponse;
import com.awd.veterinaire.dto.ModificationNotesRequest;
import com.awd.veterinaire.dto.OuvertureDossierRequest;
import com.awd.veterinaire.service.DossierMedicalService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@PreAuthorize("hasAnyRole('PERSONNEL','ADMIN')")
@ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
@ApiResponse(responseCode = "403", description = "Droits insuffisants", content = @Content)
@RequestMapping("/api/vet/records")
@RequiredArgsConstructor
@Tag(name = "Dossiers médicaux")
public class DossierMedicalController {

    private final DossierMedicalService service;

    @Operation(summary = "Ouvrir un dossier après vérification de l’animal dans MS1")
    @ApiResponse(responseCode = "400", description = "Requête invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @ApiResponse(responseCode = "409", description = "Dossier déjà ouvert", content = @Content)
    @ApiResponse(responseCode = "503", description = "MS1 indisponible", content = @Content)
    @EcritureVeterinaire
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DossierMedicalResponse ouvrir(@Valid @RequestBody OuvertureDossierRequest request) {
        return service.ouvrir(request.animalId());
    }

    @Operation(summary = "Consulter un dossier médical")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @GetMapping("/{id}")
    public DossierMedicalResponse lire(@PathVariable Long id) {
        return service.lire(id);
    }

    @Operation(summary = "Retrouver un dossier par animal")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @GetMapping("/by-animal/{animalId}")
    public DossierMedicalResponse lireParAnimal(@PathVariable Long animalId) {
        return service.lireParAnimal(animalId);
    }

    @Operation(summary = "Modifier ou effacer les notes générales")
    @ApiResponse(responseCode = "400", description = "Requête invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @EcritureVeterinaire
    @PatchMapping("/{id}")
    public DossierMedicalResponse modifierNotes(
            @PathVariable Long id, @RequestBody ModificationNotesRequest request) {
        return service.modifierNotes(id, request.notesGenerales());
    }
}
