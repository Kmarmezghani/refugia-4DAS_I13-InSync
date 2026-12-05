package com.awd.adoptions.client;

public record AnimalDto(Long id, String nom, String espece, String taille,
                        int niveauEnergie, boolean ententeEnfants,
                        boolean ententeAutresAnimaux, String statut) {
}