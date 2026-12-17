package com.awd.visites.dto;

import jakarta.validation.constraints.NotBlank;

public record InscriptionRequest(
        @NotBlank String participantId
) {}