package com.awd.ms3_familles.mapper;

import com.awd.ms3_familles.dto.FamilleRequest;
import com.awd.ms3_familles.dto.UtilisateurDto;
import com.awd.ms3_familles.entity.FamilleAccueil;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class FamilleMapper {

    public void copier(FamilleAccueil f, FamilleRequest r, UtilisateurDto u) {
        f.setUtilisateurId(u.id());
        f.setKeycloakId(u.keycloakId());
        f.setNom(u.prenom() + " " + u.nom());
        f.setEmail(u.email());
        f.setTelephone(u.telephone());
        f.setAdresse(u.adresse() == null ? null : u.adresse().values().stream()
                .filter(Objects::nonNull).map(String::valueOf)
                .collect(Collectors.joining(", ")));
        f.setCapacite(r.capacite());
        f.setEspecesAcceptees(r.especesAcceptees());
    }
}