package com.awd.utilisateurs.dto;

import com.awd.utilisateurs.entity.StatutCompte;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corps de PATCH /api/utilisateurs/{id}/statut. Le motif est obligatoire pour SUSPENDU et DESACTIVE. */
public record ChangementStatutCompteRequest(
        @NotNull StatutCompte nouveauStatut,
        @Size(max = 255) String motif
) {
}