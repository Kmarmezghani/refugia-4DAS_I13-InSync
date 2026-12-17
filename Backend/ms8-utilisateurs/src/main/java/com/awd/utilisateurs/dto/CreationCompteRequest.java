package com.awd.utilisateurs.dto;

import com.awd.utilisateurs.entity.TypeUtilisateur;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

/**
 * Corps de POST /api/utilisateurs/inscription.
 * Le mot de passe est envoye a Keycloak et n'est jamais enregistre dans MS8.
 */
public record CreationCompteRequest(
        @NotBlank @Size(max = 60) String nom,
        @NotBlank @Size(max = 60) String prenom,
        @NotBlank @Email @Size(max = 120) String email,
        @NotBlank @Size(min = 8, max = 100) String motDePasse,
        @Size(max = 20) @Pattern(regexp = "^[+0-9 ]*$", message = "chiffres, espaces et + uniquement") String telephone,
        @Valid AdresseDto adresse,
        TypeUtilisateur type
) {
}
