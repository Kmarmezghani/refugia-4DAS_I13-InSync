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
    // Le visiteur est toujours le compte connecte (sub du jeton), jamais une valeur du corps.
    // Le personnel (et donc l'ADMIN) ne reserve pas de visite : 403.
    @PreAuthorize("!hasRole('PERSONNEL')")
    public VisiteResponse creer(@Valid @RequestBody VisiteRequest request, Authentication authentication) {
        return visiteService.creer(authentication.getName(), request);
    }

    @GetMapping
    // Personnel : toutes les visites (filtres facultatifs). Client : seulement les siennes (jeton) ;
    // s'il demande le visiteurId de quelqu'un d'autre : 403.
    @PreAuthorize("hasRole('PERSONNEL') or #visiteurId == null or #visiteurId.isBlank() "
            + "or #visiteurId == authentication.name")
    public List<VisiteResponse> lister(@RequestParam(required = false) String visiteurId,
                                       @RequestParam(required = false) Long animalId,
                                       Authentication authentication) {
        boolean personnel = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PERSONNEL"));
        String filtre = personnel ? visiteurId : authentication.getName();
        return visiteService.lister(filtre, animalId);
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