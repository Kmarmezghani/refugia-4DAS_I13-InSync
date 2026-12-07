package com.awd.animaux.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Fiche de présentation d'un animal pour l'adoption.
 * L'identité (nom, espèce, statut…) reste dans Animal ; la fiche porte
 * ce qui décrit l'animal aux futurs adoptants et peut évoluer souvent.
 */
@Entity
@Table(name = "fiche")
public class Fiche {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "animal_id", nullable = false, unique = true)
    private Animal animal;

    @Column(length = 1000)
    private String description;

    @Column(name = "niveau_energie", nullable = false)
    private int niveauEnergie;

    @Column(name = "entente_enfants", nullable = false)
    private boolean ententeEnfants;

    @Column(name = "entente_autres_animaux", nullable = false)
    private boolean ententeAutresAnimaux;

    @Column(name = "besoins_particuliers", length = 500)
    private String besoinsParticuliers;

    @Column(nullable = false)
    private boolean publiee;

    @Column(name = "date_mise_a_jour", nullable = false)
    private LocalDateTime dateMiseAJour;

    protected Fiche() {
        // requis par JPA
    }

    public Fiche(Animal animal, String description, int niveauEnergie,
                 boolean ententeEnfants, boolean ententeAutresAnimaux,
                 String besoinsParticuliers) {
        this.animal = animal;
        this.publiee = false;
        mettreAJour(description, niveauEnergie, ententeEnfants, ententeAutresAnimaux, besoinsParticuliers);
    }

    public void mettreAJour(String description, int niveauEnergie,
                            boolean ententeEnfants, boolean ententeAutresAnimaux,
                            String besoinsParticuliers) {
        this.description = description;
        this.niveauEnergie = niveauEnergie;
        this.ententeEnfants = ententeEnfants;
        this.ententeAutresAnimaux = ententeAutresAnimaux;
        this.besoinsParticuliers = besoinsParticuliers;
        this.dateMiseAJour = LocalDateTime.now();
    }

    public void publier() {
        this.publiee = true;
        this.dateMiseAJour = LocalDateTime.now();
    }

    public void retirer() {
        this.publiee = false;
        this.dateMiseAJour = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Animal getAnimal() { return animal; }
    public String getDescription() { return description; }
    public int getNiveauEnergie() { return niveauEnergie; }
    public boolean isEntenteEnfants() { return ententeEnfants; }
    public boolean isEntenteAutresAnimaux() { return ententeAutresAnimaux; }
    public String getBesoinsParticuliers() { return besoinsParticuliers; }
    public boolean isPubliee() { return publiee; }
    public LocalDateTime getDateMiseAJour() { return dateMiseAJour; }
}