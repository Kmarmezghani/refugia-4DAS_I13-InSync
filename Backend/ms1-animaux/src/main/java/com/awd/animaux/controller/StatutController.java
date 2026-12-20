package com.awd.animaux.controller;

import com.awd.animaux.common.security.SecurityConfig;
import com.awd.animaux.dto.AnimalResponse;
import com.awd.animaux.dto.ChangementStatutRequest;
import com.awd.animaux.dto.HistoriqueResponse;
import com.awd.animaux.service.AnimalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/animaux")
@Tag(name = "Statuts et historique", description = "Cycle de vie d'un animal et parcours de ses statuts")
public class StatutController {

    private final AnimalService service;

    public StatutController(AnimalService service) {
        this.service = service;
    }

    @PatchMapping("/{id}/statut")
    @PreAuthorize(SecurityConfig.PERSONNEL)
    @Operation(summary = "Changer le statut (PERSONNEL ; 409 si transition interdite, publie StatutAnimalModifié)")
    public AnimalResponse changerStatut(@PathVariable Long id, @Valid @RequestBody ChangementStatutRequest request) {
        return service.changerStatut(id, request);
    }

    @GetMapping("/{id}/historique")
    @PreAuthorize(SecurityConfig.PERSONNEL)
    @Operation(summary = "Parcours des statuts de l'animal (PERSONNEL)")
    public List<HistoriqueResponse> historique(@PathVariable Long id) {
        return service.historique(id);
    }
}