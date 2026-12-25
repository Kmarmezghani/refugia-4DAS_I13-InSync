package com.awd.adoptions.controller;

import com.awd.adoptions.common.security.EmailConnecte;
import com.awd.adoptions.dto.*;
import com.awd.adoptions.service.DemandeService;
import com.awd.adoptions.service.ScoreService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/demandes")
@RequiredArgsConstructor
public class DemandeController {

    private final DemandeService service;
    private final ScoreService scoreService;

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public DemandeResponse creer(@Valid @RequestBody DemandeRequest request, Authentication auth) {
        return service.creer(auth.getName(), EmailConnecte.de(auth), request);
    }

    @GetMapping
    @PreAuthorize("hasRole('PERSONNEL')")
    public List<DemandeResponse> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('PERSONNEL') or (hasRole('CLIENT') and @acces.maDemande(#id, authentication))")
    public DemandeResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/client/{clientId}")
    @PreAuthorize("hasRole('PERSONNEL') or (hasRole('CLIENT') and @acces.estMoi(#clientId, authentication))")
    public List<DemandeResponse> listerParClient(@PathVariable String clientId) {
        return service.listerParClient(clientId);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('PERSONNEL') or (hasRole('CLIENT') and @acces.maDemande(#id, authentication))")
    public DemandeResponse annuler(@PathVariable Long id) {
        return service.annuler(id);
    }

    @PutMapping("/{id}/statut")
    @PreAuthorize("hasRole('PERSONNEL')")
    public DemandeResponse changerStatut(@PathVariable Long id, @Valid @RequestBody StatutRequest request) {
        return service.changerStatut(id, request);
    }

    @GetMapping("/{id}/score")
    @PreAuthorize("hasRole('PERSONNEL')")
    public ScoreResponse score(@PathVariable Long id) {
        return scoreService.calculerScore(id);
    }

    @GetMapping("/{id}/compatibilite")
    @PreAuthorize("hasRole('PERSONNEL')")
    public CompatibiliteResponse compatibilite(@PathVariable Long id) {
        return scoreService.detail(id);
    }
}