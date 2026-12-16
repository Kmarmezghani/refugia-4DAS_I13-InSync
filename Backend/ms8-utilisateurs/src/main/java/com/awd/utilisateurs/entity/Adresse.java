package com.awd.utilisateurs.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/** Adresse postale, stockée dans la table utilisateur (objet valeur, sans identifiant propre). */
@Embeddable
public class Adresse {

    @Column(name = "adresse_rue", length = 120)
    private String rue;

    @Column(name = "adresse_code_postal", length = 10)
    private String codePostal;

    @Column(name = "adresse_ville", length = 60)
    private String ville;

    @Column(name = "adresse_pays", length = 60)
    private String pays;

    protected Adresse() {
        // pour JPA
    }

    public Adresse(String rue, String codePostal, String ville, String pays) {
        this.rue = rue;
        this.codePostal = codePostal;
        this.ville = ville;
        this.pays = pays;
    }

    public String getRue() { return rue; }
    public String getCodePostal() { return codePostal; }
    public String getVille() { return ville; }
    public String getPays() { return pays; }
}