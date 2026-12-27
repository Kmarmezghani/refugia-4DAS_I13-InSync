package com.awd.dons.dto;

import com.awd.dons.entity.StatutDon;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record DonResponse(
        String id,
        String donateurId,
        Long animalId,
        BigDecimal montant,
        StatutDon statut,
        LocalDateTime dateDon,
        String message,
        String paiementId,
        String numeroRecu,
        String donateurEmail
) {
}