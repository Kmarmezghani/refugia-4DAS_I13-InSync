package com.awd.visites.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.awd.visites.dto.EvenementRequest;
import com.awd.visites.dto.EvenementResponse;
import com.awd.visites.dto.InscriptionResponse;
import com.awd.visites.service.EvenementService;
import com.awd.visites.service.InscriptionService;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/evenements")
@RequiredArgsConstructor
public class EvenementController {

    private final EvenementService evenementService;
    private final InscriptionService inscriptionService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PERSONNEL')")
    public EvenementResponse creer(@Valid @RequestBody EvenementRequest request) {
        return evenementService.creer(request);
    }

    @GetMapping
    public List<EvenementResponse> lister(@RequestParam(defaultValue = "false") boolean aVenir) {
        return evenementService.lister(aVenir);
    }

    // Les inscriptions du compte connecte : permet au site de savoir a quels evenements il est deja inscrit.
    @GetMapping("/mes-inscriptions")
    public List<InscriptionResponse> mesInscriptions(Authentication authentication) {
        return inscriptionService.listerPourParticipant(authentication.getName());
    }

    // Seul l'administrateur annule un evenement (le personnel peut le creer, pas l'annuler).
    @PatchMapping("/{id}/annuler")
    @PreAuthorize("hasRole('ADMIN')")
    public EvenementResponse annuler(@PathVariable Long id) {
        return evenementService.annuler(id);
    }
}