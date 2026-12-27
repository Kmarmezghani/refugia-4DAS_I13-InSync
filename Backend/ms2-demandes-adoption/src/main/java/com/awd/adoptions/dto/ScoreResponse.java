package com.awd.adoptions.dto;

import java.time.LocalDateTime;

public record ScoreResponse(Long demandeId, int scoreTotal, LocalDateTime dateCalcul) {
}