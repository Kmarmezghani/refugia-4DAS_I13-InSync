package com.awd.ms3_familles.dto;

import java.util.Map;

public record UtilisateurDto(Long id, String keycloakId, String nom, String prenom,
                             String email, String telephone,
                             Map<String, Object> adresse, String statut) {}