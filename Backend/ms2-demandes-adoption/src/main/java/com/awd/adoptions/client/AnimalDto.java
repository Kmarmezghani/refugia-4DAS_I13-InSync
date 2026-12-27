package com.awd.adoptions.client;

public record AnimalDto(Long id, String nom, String espece, String taille,
                        Integer niveauEnergie, Boolean ententeEnfants,
                        Boolean ententeAutresAnimaux, String statut) {
}