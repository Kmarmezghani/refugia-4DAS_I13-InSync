package com.awd.ms3_familles.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.util.List;

public record FamilleRequest(
        @NotNull Long utilisateurId,
        @NotNull @Positive Integer capacite,
        List<String> especesAcceptees) {}