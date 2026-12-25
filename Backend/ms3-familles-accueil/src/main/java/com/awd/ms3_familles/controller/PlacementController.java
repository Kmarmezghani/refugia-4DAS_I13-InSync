package com.awd.ms3_familles.controller;

import com.awd.ms3_familles.dto.PageResponse;
import com.awd.ms3_familles.dto.PlacementRequest;
import com.awd.ms3_familles.entity.Placement;
import com.awd.ms3_familles.enums.IssuePlacement;
import com.awd.ms3_familles.enums.StatutPlacement;
import com.awd.ms3_familles.service.PlacementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/placements")
@PreAuthorize("hasAnyRole('ADMIN', 'PERSONNEL')")

public class PlacementController {

    private final PlacementService service;

    public PlacementController(PlacementService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Placement> createPlacement(@Valid @RequestBody PlacementRequest request) {
        Placement nouveauPlacement = service.creerPlacement(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(nouveauPlacement);
    }
    @GetMapping
    public ResponseEntity<PageResponse<Placement>> getAllPlacements(
            @RequestParam(required = false) StatutPlacement statut,
            @RequestParam(required = false) Long familleId,
            @RequestParam(required = false) Long animalId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                PageResponse.de(service.getPlacements(statut, familleId, animalId), page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Placement> getPlacementById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getPlacementById(id));
    }
    @PatchMapping("/{id}/terminer")
    public ResponseEntity<Placement> terminerPlacement(
            @PathVariable Long id,
            @RequestParam IssuePlacement issue) {
        return ResponseEntity.ok(service.terminerPlacement(id, issue));
    }

    @PatchMapping("/{id}/annuler")
    public ResponseEntity<Placement> annulerPlacement(@PathVariable Long id) {
        return ResponseEntity.ok(service.annulerPlacement(id));
    }
}
