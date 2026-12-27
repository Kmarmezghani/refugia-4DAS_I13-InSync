package com.awd.veterinaire.controller;

import com.awd.veterinaire.dto.AnnulationSoinRequest;
import com.awd.veterinaire.dto.AnnulationSoinResponse;
import com.awd.veterinaire.service.AnnulationSoinService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AnnulationSoinController {
    private final AnnulationSoinService service;

    @PostMapping("/api/vet/{type:consultations|vaccinations|treatments}/{id}/annulation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Annuler un soin et conserver la trace de l’annulation")
    public void annuler(@PathVariable String type, @PathVariable long id,
                        @Valid @RequestBody AnnulationSoinRequest request, Authentication auteur) {
        service.annuler(type, id, auteur.getName(), request.motif());
    }

    @GetMapping("/api/vet/records/{id}/annulations")
    @Operation(summary = "Consulter l’historique des annulations d’un dossier")
    public List<AnnulationSoinResponse> historique(@PathVariable long id) {
        return service.historique(id);
    }
}
