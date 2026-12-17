package com.awd.utilisateurs.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

/** Corps de PUT /api/utilisateurs/{id} : le profil, sans le type ni le statut (réservés à l'administration). */
public record ProfilRequest(
        @NotBlank @Size(max = 60) String nom,
        @NotBlank @Size(max = 60) String prenom,
        @NotBlank @Email @Size(max = 120) String email,
        @Size(max = 20) @Pattern(regexp = "^[+0-9 ]*$", message = "chiffres, espaces et + uniquement") String telephone,
        @Valid AdresseDto adresse
) {
}