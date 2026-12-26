package com.awd.dons.controller;

import com.awd.dons.dto.DonRequest;
import com.awd.dons.dto.DonResponse;
import com.awd.dons.dto.PaiementDonRequest;
import com.awd.dons.dto.PaiementResponse;
import com.awd.dons.service.DonService;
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
@RequestMapping("/api/dons")
@RequiredArgsConstructor
@Tag(name = "Dons")
public class DonController {

    private final DonService donService;

    @PostMapping
    @PreAuthorize("hasAnyRole('CLIENT','PERSONNEL')")
    @Operation(summary = "Enregistrer un don")
    public ResponseEntity<DonResponse> creer(@Valid @RequestBody DonRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(donService.creer(req));
    }

    @GetMapping
    @PreAuthorize("hasRole('PERSONNEL')")
    @Operation(summary = "Lister et filtrer les dons")
    public List<DonResponse> rechercher(@RequestParam(required = false) Long animalId,
                                        @RequestParam(required = false) String donateurId) {
        return donService.rechercher(animalId, donateurId);
    }

    @GetMapping("/mes-dons")
    @PreAuthorize("hasAnyRole('CLIENT','PERSONNEL')")
    @Operation(summary = "Les dons de l'utilisateur connecté")
    public List<DonResponse> mesDons(@AuthenticationPrincipal Jwt jwt) {
        return donService.mesDons(jwt.getSubject());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT','PERSONNEL')")
    @Operation(summary = "Détail d'un don")
    public DonResponse getById(@PathVariable String id) {
        return donService.getById(id);
    }

    @PostMapping("/{id}/paiements")
    @PreAuthorize("hasAnyRole('CLIENT','PERSONNEL')")
    @Operation(summary = "Payer un don en attente")
    public ResponseEntity<PaiementResponse> payer(@PathVariable String id,
                                                  @Valid @RequestBody PaiementDonRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(donService.payerDon(id, req));
    }

    @PatchMapping("/{id}/annuler")
    @PreAuthorize("hasRole('PERSONNEL')")
    @Operation(summary = "Annuler un don")
    public DonResponse annuler(@PathVariable String id) {
        return donService.annuler(id);
    }
}