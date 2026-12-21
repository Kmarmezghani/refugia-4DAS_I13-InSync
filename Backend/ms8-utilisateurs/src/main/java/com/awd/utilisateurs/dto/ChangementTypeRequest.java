package com.awd.utilisateurs.dto;

import com.awd.utilisateurs.entity.TypeUtilisateur;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Corps de PATCH /api/utilisateurs/{id}/type. */
public record ChangementTypeRequest(
        @NotNull TypeUtilisateur nouveauType,
        @Size(max = 255) String motif
) {
}