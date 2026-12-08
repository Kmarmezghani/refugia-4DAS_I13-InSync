package com.awd.utilisateurs.dto;

import com.awd.utilisateurs.entity.StatutCompte;
import com.awd.utilisateurs.entity.TypeUtilisateur;

import java.time.LocalDateTime;

/** Profil complet (GET /api/utilisateurs/{id}), lisible aussi par les autres microservices. */
public record UtilisateurResponse(
        Long id,
        String keycloakId,
        String nom,
        String prenom,
        String email,
        String telephone,
        AdresseDto adresse,
        TypeUtilisateur type,
        StatutCompte statut,
        LocalDateTime dateInscription,
        PreferencesDto preferences
) {
}