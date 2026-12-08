package com.awd.utilisateurs.dto;

import com.awd.utilisateurs.entity.StatutCompte;
import com.awd.utilisateurs.entity.TypeUtilisateur;

/** Ligne de la liste paginée (GET /api/utilisateurs). */
public record UtilisateurResume(
        Long id,
        String nom,
        String prenom,
        String email,
        TypeUtilisateur type,
        StatutCompte statut
) {
}