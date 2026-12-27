package com.awd.veterinaire.controller;

import com.awd.veterinaire.common.security.EcritureVeterinaire;
import com.awd.veterinaire.dto.ConsultationRequest;
import com.awd.veterinaire.dto.CorrectionConsultationRequest;
import com.awd.veterinaire.dto.ConsultationResponse;
import com.awd.veterinaire.service.ConsultationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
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
@Tag(name = "Consultations")
public class ConsultationController {

    private final ConsultationService service;

    @Operation(summary = "Corriger une consultation")
    @EcritureVeterinaire
    @PutMapping("/consultations/{id}")
    public ConsultationResponse corriger(@PathVariable Long id, @Valid @RequestBody CorrectionConsultationRequest request) {
        return service.corriger(id, request);
    }

    @Operation(summary = "Enregistrer une consultation et notifier le personnel")
    @ApiResponse(responseCode = "400", description = "Requête invalide", content = @Content)
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @EcritureVeterinaire
    @PostMapping("/consultations")
    @ResponseStatus(HttpStatus.CREATED)
    public ConsultationResponse enregistrer(@Valid @RequestBody ConsultationRequest request) {
        return service.enregistrer(request);
    }

    @Operation(summary = "Consulter une consultation")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @GetMapping("/consultations/{id}")
    public ConsultationResponse lire(@PathVariable Long id) {
        return service.lire(id);
    }

    @Operation(summary = "Consulter l’historique des consultations du dossier")
    @ApiResponse(responseCode = "404", description = "Ressource introuvable", content = @Content)
    @GetMapping("/records/{id}/consultations")
    public List<ConsultationResponse> historique(@PathVariable Long id) {
        return service.historique(id);
    }
}
