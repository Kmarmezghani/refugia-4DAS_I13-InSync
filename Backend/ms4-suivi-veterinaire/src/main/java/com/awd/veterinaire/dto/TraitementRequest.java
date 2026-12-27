package com.awd.veterinaire.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TraitementRequest(
        @NotNull @Positive @Schema(example = "1") Long dossierId,
        @NotBlank @Size(max = 2000) String medicament,
        @NotBlank @Size(max = 2000) String posologie,
        @NotNull LocalDate dateDebut,
        LocalDate dateFin
) {
}
