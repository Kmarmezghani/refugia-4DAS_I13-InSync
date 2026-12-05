package com.awd.dons.dto;


import java.time.LocalDate;

public record DonateurResponse(
        String id,
        String nom,
        String email,
        String telephone,
        LocalDate dateInscription
) {
}