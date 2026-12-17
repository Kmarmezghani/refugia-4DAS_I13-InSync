package com.awd.visites.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import com.awd.visites.dto.VisiteRequest;
import com.awd.visites.dto.VisiteResponse;
import com.awd.visites.service.VisiteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/visites")
@RequiredArgsConstructor
public class VisiteController {

    private final VisiteService visiteService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PERSONNEL') or #request.visiteurId() == null or #request.visiteurId().isBlank() "
            + "or #request.visiteurId() == authentication.name")
    public VisiteResponse creer(@Valid @RequestBody VisiteRequest request, Authentication authentication) {
        // le visiteur est le compte connecte (id Keycloak du token) ; seul le personnel peut reserver pour quelqu'un d'autre
        String visiteurId = (request.visiteurId() == null || request.visiteurId().isBlank())
                ? authentication.getName()
                : request.visiteurId();
        return visiteService.creer(new VisiteRequest(visiteurId, request.animalId(), request.creneauId()));
    }

    @GetMapping
    @PreAuthorize("hasRole('PERSONNEL') or #visiteurId == authentication.name")
    public List<VisiteResponse> lister(@RequestParam(required = false) String visiteurId,
                                       @RequestParam(required = false) Long animalId) {
        return visiteService.lister(visiteurId, animalId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('PERSONNEL') or @acces.maVisite(#id, authentication)")
    public void annuler(@PathVariable Long id,
                        @RequestParam(required = false) String motif,
                        Authentication authentication) {
        boolean personnel = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PERSONNEL"));
        visiteService.annuler(id, motif, personnel);
    }

    @PatchMapping("/{id}/effectuee")
    @PreAuthorize("hasRole('PERSONNEL')")
    public VisiteResponse marquerEffectuee(@PathVariable Long id) {
        return visiteService.marquerEffectuee(id);
    }
}