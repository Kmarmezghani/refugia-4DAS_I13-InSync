package com.awd.veterinaire.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CorrectionTraitementRequest(
        @NotBlank @Size(max = 2000) String medicament,
        @NotBlank @Size(max = 2000) String posologie,
        @NotNull LocalDate dateDebut,
        LocalDate dateFin
) {}
