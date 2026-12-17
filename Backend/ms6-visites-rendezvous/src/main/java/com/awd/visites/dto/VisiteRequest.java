package com.awd.visites.dto;

import jakarta.validation.constraints.NotNull;

public record VisiteRequest(
        String visiteurId,   // facultatif : par defaut, le compte connecte (token)
        @NotNull Long animalId,
        @NotNull Long creneauId
) {}