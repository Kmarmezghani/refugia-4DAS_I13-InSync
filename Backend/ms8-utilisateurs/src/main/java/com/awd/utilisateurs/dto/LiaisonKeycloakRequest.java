package com.awd.utilisateurs.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Corps de PATCH /api/utilisateurs/{id}/keycloak : relie le profil au compte Keycloak ("sub" du jeton). */
public record LiaisonKeycloakRequest(
        @NotBlank @Size(max = 64) String keycloakId
) {
}