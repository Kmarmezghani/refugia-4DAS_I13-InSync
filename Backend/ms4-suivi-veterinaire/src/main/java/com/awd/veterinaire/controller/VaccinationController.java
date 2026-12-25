package com.awd.veterinaire.controller;

import com.awd.veterinaire.common.security.EcritureVeterinaire;
import com.awd.veterinaire.dto.CorrectionVaccinationRequest;
import com.awd.veterinaire.dto.VaccinationRequest;
import com.awd.veterinaire.dto.VaccinationResponse;
import com.awd.veterinaire.entity.StatutVaccination;
import com.awd.veterinaire.service.VaccinationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@PreAuthorize("hasAnyRole('PERSONNEL','ADMIN')")
@ApiResponse(responseCode = "401", description = "Jeton absent ou invalide", content = @Content)
@ApiResponse(responseCode = "403", description = "Droits insuffisants", content = @Content)
@RequestMapping("/api/vet")
@RequiredArgsConstructor
@Tag(name = "Vaccinations")
public class VaccinationController {

    private final VaccinationService service;

    @Operation(summary = "Enregistrer une vaccination")
    @ApiResponse(responseCode = "400", description = "Requête invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @EcritureVeterinaire
    @PostMapping("/vaccinations")
    @ResponseStatus(HttpStatus.CREATED)
    public VaccinationResponse enregistrer(@Valid @RequestBody VaccinationRequest request) {
        return service.enregistrer(request);
    }

    @Operation(summary = "Consulter les vaccinations du dossier")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @GetMapping("/records/{id}/vaccinations")
    public List<VaccinationResponse> historique(@PathVariable Long id) {
        return service.historique(id);
    }

    @Operation(summary = "Filtrer les rappels par statut ou date limite exclusive")
    @ApiResponse(responseCode = "400", description = "Requête invalide", content = @Content)
    @GetMapping("/vaccinations/reminders")
    public List<VaccinationResponse> rappels(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate beforeDate,
            @RequestParam(required = false) StatutVaccination statut) {
        return service.rappels(beforeDate, statut);
    }

    @Operation(summary = "Corriger une vaccination ou son rappel")
    @ApiResponse(responseCode = "400", description = "Requête invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @EcritureVeterinaire
    @PatchMapping("/vaccinations/{id}")
    public VaccinationResponse corriger(@PathVariable Long id,
            @Valid @RequestBody CorrectionVaccinationRequest request) {
        return service.corriger(id, request);
    }
}
