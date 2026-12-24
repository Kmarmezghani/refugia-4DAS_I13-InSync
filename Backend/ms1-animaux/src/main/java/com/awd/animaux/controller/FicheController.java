package com.awd.animaux.controller;

import com.awd.animaux.common.security.SecurityConfig;
import com.awd.animaux.dto.FicheRequest;
import com.awd.animaux.dto.FicheResponse;
import com.awd.animaux.dto.PublicationRequest;
import com.awd.animaux.service.AnimalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/animaux")
@Tag(name = "Fiches", description = "Fiche de présentation d'un animal pour l'adoption (relation 1-1)")
public class FicheController {

    private final AnimalService service;

    public FicheController(AnimalService service) {
        this.service = service;
    }

    @GetMapping("/{id}/fiche")
    @Operation(summary = "Consulter la fiche de présentation d'un animal (utilisateur connecté)")
    public FicheResponse fiche(@PathVariable Long id) {
        return service.fiche(id);
    }

    @PutMapping("/{id}/fiche")
    @PreAuthorize(SecurityConfig.PERSONNEL)
    @Operation(summary = "Modifier la fiche (PERSONNEL ; description, énergie, ententes, besoins particuliers)")
    public FicheResponse modifierFiche(@PathVariable Long id, @Valid @RequestBody FicheRequest request) {
        return service.modifierFiche(id, request);
    }

    @PatchMapping("/{id}/fiche/publication")
    @PreAuthorize(SecurityConfig.PERSONNEL)
    @Operation(summary = "Publier ou retirer la fiche (PERSONNEL ; 409 si sans description ou sans photo)")
    public FicheResponse changerPublication(@PathVariable Long id, @Valid @RequestBody PublicationRequest request) {
        return service.changerPublication(id, request);
    }
}