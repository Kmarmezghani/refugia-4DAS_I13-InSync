package com.awd.visites.dto;

import jakarta.validation.constraints.NotNull;

public record VisiteRequest(
        // Pas de visiteurId : le visiteur est toujours le compte connecte (sub du jeton).
        @NotNull Long animalId,
        @NotNull Long creneauId
) {}