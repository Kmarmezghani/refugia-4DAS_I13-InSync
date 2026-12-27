package com.awd.veterinaire.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnnulationSoinRequest(@NotBlank @Size(max = 500) String motif) {}
