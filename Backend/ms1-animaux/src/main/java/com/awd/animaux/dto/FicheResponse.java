package com.awd.animaux.dto;

import java.time.LocalDateTime;

/** Fiche de présentation d'un animal (GET /api/animaux/{id}/fiche). */
public record FicheResponse(
        Long id,
        Long animalId,
        String description,
        int niveauEnergie,
        boolean ententeEnfants,
        boolean ententeAutresAnimaux,
        String besoinsParticuliers,
        boolean publiee,
        LocalDateTime dateMiseAJour
) {
}