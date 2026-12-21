package com.awd.utilisateurs.dto;

import jakarta.validation.constraints.Size;

/** Adresse postale (facultative dans son ensemble). */
public record AdresseDto(
        @Size(max = 120) String rue,
        @Size(max = 10) String codePostal,
        @Size(max = 60) String ville,
        @Size(max = 60) String pays
) {
}