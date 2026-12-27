package com.awd.veterinaire.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record VaccinationRequest(
        @NotNull @Positive @Schema(example = "1") Long dossierId,
        @NotBlank @Size(max = 2000) @Schema(example = "Rage") String vaccin,
        @NotNull @PastOrPresent LocalDate dateVaccination,
        LocalDate dateRappel
) {
}
