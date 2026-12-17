package com.awd.visites.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record VisiteRequest(
        @NotBlank String visiteurId,
        @NotNull Long animalId,
        @NotNull Long creneauId,
        String nomAnimal,
        String espece
) {}