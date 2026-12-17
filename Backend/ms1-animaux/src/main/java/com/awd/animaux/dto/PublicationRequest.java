package com.awd.animaux.dto;

import jakarta.validation.constraints.NotNull;

/** Corps de PATCH /api/animaux/{id}/fiche/publication. */
public record PublicationRequest(@NotNull Boolean publiee) {
}