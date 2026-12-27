package com.awd.adoptions.controller;

import com.awd.adoptions.dto.ProfilRequest;
import com.awd.adoptions.dto.ProfilResponse;
import com.awd.adoptions.dto.ProfilUpdateRequest;
import com.awd.adoptions.service.ProfilService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/profils")
@RequiredArgsConstructor
public class ProfilController {

    private final ProfilService service;

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public ProfilResponse creer(@Valid @RequestBody ProfilRequest request, Authentication auth) {
        return service.creer(auth.getName(), request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('PERSONNEL') or (hasRole('CLIENT') and @acces.monProfil(#id, authentication))")
    public ProfilResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/client/{clientId}")
    @PreAuthorize("hasRole('PERSONNEL') or (hasRole('CLIENT') and @acces.estMoi(#clientId, authentication))")
    public ProfilResponse trouverParClient(@PathVariable String clientId) {
        return service.trouverParClient(clientId);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CLIENT') and @acces.monProfil(#id, authentication)")
    public ProfilResponse modifier(@PathVariable Long id, @Valid @RequestBody ProfilUpdateRequest request) {
        return service.modifier(id, request);
    }

    @GetMapping
    @PreAuthorize("hasRole('PERSONNEL')")
    public List<ProfilResponse> lister() {
        return service.lister();
    }
}