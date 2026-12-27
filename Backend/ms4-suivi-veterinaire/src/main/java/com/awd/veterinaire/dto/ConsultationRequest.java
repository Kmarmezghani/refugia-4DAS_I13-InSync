package com.awd.veterinaire.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ConsultationRequest(
        @NotNull @Positive @Schema(example = "1") Long dossierId,
        @NotNull @PastOrPresent LocalDate dateConsultation,
        @NotBlank @Size(max = 2000) @Schema(example = "Contrôle de routine") String motif,
        @Size(max = 2000) String diagnostic,
        @Positive @DecimalMax("1000000") Double poids,
        @Positive @DecimalMax("100") Double temperature,
        @Size(max = 2000) String remarques
) {
}
