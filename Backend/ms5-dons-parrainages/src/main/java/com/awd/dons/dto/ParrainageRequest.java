package com.awd.dons.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ParrainageRequest(
        @NotBlank(message = "Le donateur est obligatoire")
        String donateurId,

        @NotNull(message = "L'animal est obligatoire")
        Long animalId,

        @NotNull(message = "Le montant mensuel est obligatoire")
        @Positive(message = "Le montant mensuel doit être positif")
        BigDecimal montantMensuel
) {
}
