package com.awd.utilisateurs.controller;

import com.awd.utilisateurs.dto.CreationCompteRequest;
import com.awd.utilisateurs.dto.UtilisateurResponse;
import com.awd.utilisateurs.service.CompteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/utilisateurs")
@Tag(name = "Inscription", description = "Creation d'un compte (sans etre connecte)")
public class InscriptionCompteController {

    private final CompteService service;

    public InscriptionCompteController(CompteService service) {
        this.service = service;
    }

    @PostMapping("/inscription")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements
    @Operation(summary = "Creer un compte dans Keycloak et dans MS8")
    public UtilisateurResponse inscrire(@Valid @RequestBody CreationCompteRequest request) {
        return service.inscrire(request);
    }
}
