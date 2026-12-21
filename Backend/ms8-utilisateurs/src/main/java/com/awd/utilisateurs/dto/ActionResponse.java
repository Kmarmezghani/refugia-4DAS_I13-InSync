package com.awd.utilisateurs.dto;

import java.time.LocalDateTime;

/** Ligne du journal d'administration (GET /api/utilisateurs/{id}/journal). */
public record ActionResponse(
        Long id,
        String action,
        String detail,
        String motif,
        String auteur,
        LocalDateTime dateAction
) {
}