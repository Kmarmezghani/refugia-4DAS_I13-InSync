package com.awd.ms3_familles.common.config;

import com.awd.ms3_familles.repository.FamilleRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("acces")
public class Acces {
    private final FamilleRepository repository;

    public Acces(FamilleRepository repository) { this.repository = repository; }

    public boolean estMaFamille(Long familleId, Authentication auth) {
        return repository.existsByIdAndKeycloakId(familleId, auth.getName());
    }
}