package com.awd.dons.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecuResponse(
        String numero,
        LocalDateTime dateEmission,
        BigDecimal montant,
        String paiementId,
        String donateurNom,
        String donateurEmail
) {
}