package com.awd.animaux.dto;

import jakarta.validation.constraints.*;

/** Corps de PUT /api/animaux/{id}/fiche. */
public record FicheRequest(
        @Size(max = 1000) String description,
        @NotNull @Min(1) @Max(5) Integer niveauEnergie,
        @NotNull Boolean ententeEnfants,
        @NotNull Boolean ententeAutresAnimaux,
        @Size(max = 500) String besoinsParticuliers
) {
}