package com.awd.veterinaire.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

public record CorrectionConsultationRequest(
        @NotNull @PastOrPresent LocalDate dateConsultation,
        @NotBlank @Size(max = 2000) String motif,
        @Size(max = 2000) String diagnostic,
        @Positive @DecimalMax("1000000") Double poids,
        @Positive @DecimalMax("100") Double temperature,
        @Size(max = 2000) String remarques
) {}
