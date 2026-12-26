package com.awd.ms3_familles.controller;

import com.awd.ms3_familles.dto.FamilleRequest;
import com.awd.ms3_familles.dto.PageResponse;
import com.awd.ms3_familles.entity.FamilleAccueil;
import com.awd.ms3_familles.entity.Placement;
import com.awd.ms3_familles.enums.StatutFamille;
import com.awd.ms3_familles.service.FamilleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/familles")
@PreAuthorize("hasAnyRole('ADMIN', 'PERSONNEL')")
public class FamilleController {

    private final FamilleService service;

    public FamilleController(FamilleService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<FamilleAccueil> createFamille(@Valid @RequestBody FamilleRequest request) {
        FamilleAccueil nouvelleFamille = service.creerFamille(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(nouvelleFamille);
    }

    @GetMapping
    public ResponseEntity<PageResponse<FamilleAccueil>> getAllFamilles(
            @RequestParam(required = false) StatutFamille statut,
            @RequestParam(required = false) String espece,
            @RequestParam(defaultValue = "false") boolean disponibles,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(
                PageResponse.de(service.getFamilles(statut, espece, disponibles), page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FamilleAccueil> getFamilleById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getFamilleById(id));
    }

    @PatchMapping("/{id}/statut")
    public ResponseEntity<FamilleAccueil> changerStatut(@PathVariable Long id,
                                                        @RequestParam StatutFamille statut) {
        return ResponseEntity.ok(service.changerStatut(id, statut));
    }

    @PutMapping("/{id}")
    public ResponseEntity<FamilleAccueil> modifierFamille(@PathVariable Long id,
                                                          @Valid @RequestBody FamilleRequest request) {
        return ResponseEntity.ok(service.modifierFamille(id, request));
    }

    @PreAuthorize("hasAnyRole('ADMIN', 'PERSONNEL') or @acces.estMaFamille(#id, authentication)")
    @GetMapping("/{id}/placements")
    public ResponseEntity<List<Placement>> getPlacements(@PathVariable Long id) {
        return ResponseEntity.ok(service.getPlacementsDeFamille(id));
    }

    @GetMapping("/ma-famille")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<FamilleAccueil> maFamille(Authentication auth) {
        return ResponseEntity.ok(service.getMaFamille(auth.getName()));
    }
}