package com.awd.utilisateurs.dto;

import com.awd.utilisateurs.entity.TypeUtilisateur;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

/** Corps de POST /api/utilisateurs. Le keycloakId est facultatif tant que Keycloak n'est pas branché. */
public record UtilisateurRequest(
        @Size(max = 64) String keycloakId,
        @NotBlank @Size(max = 60) String nom,
        @NotBlank @Size(max = 60) String prenom,
        @NotBlank @Email @Size(max = 120) String email,
        @Size(max = 20) @Pattern(regexp = "^[+0-9 ]*$", message = "chiffres, espaces et + uniquement") String telephone,
        @Valid AdresseDto adresse,
        @NotNull TypeUtilisateur type
) {
}