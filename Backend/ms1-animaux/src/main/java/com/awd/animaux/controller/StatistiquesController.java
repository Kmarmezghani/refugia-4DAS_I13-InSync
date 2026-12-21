package com.awd.animaux.controller;

import com.awd.animaux.common.security.SecurityConfig;
import com.awd.animaux.dto.StatistiquesResponse;
import com.awd.animaux.service.AnimalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/animaux")
@Tag(name = "Statistiques", description = "Indicateurs du refuge")
public class StatistiquesController {

    private final AnimalService service;

    public StatistiquesController(AnimalService service) {
        this.service = service;
    }

    @GetMapping("/statistiques")
    @PreAuthorize(SecurityConfig.PERSONNEL)
    @Operation(summary = "Nombre d'animaux par statut et par espèce, durée moyenne de séjour (PERSONNEL)")
    public StatistiquesResponse statistiques() {
        return service.statistiques();
    }
}