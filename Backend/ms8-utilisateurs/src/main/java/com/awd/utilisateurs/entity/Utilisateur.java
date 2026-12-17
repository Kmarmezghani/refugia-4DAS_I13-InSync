package com.awd.utilisateurs.entity;

import com.awd.utilisateurs.common.exception.ConflitMetierException;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Profil métier d'un utilisateur. L'authentification (mot de passe, rôles) est gérée par Keycloak ;
 * le lien se fait par keycloakId (champ "sub" du jeton). Le journal d'administration lui est rattaché.
 */
@Entity
@Table(name = "utilisateur")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant du compte Keycloak. Vide tant que le compte n'est pas relié. */
    @Column(name = "keycloak_id", unique = true, length = 64)
    private String keycloakId;

    @Column(nullable = false, length = 60)
    private String nom;

    @Column(nullable = false, length = 60)
    private String prenom;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(length = 20)
    private String telephone;

    @Embedded
    private Adresse adresse;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_utilisateur", nullable = false, length = 20)
    private TypeUtilisateur type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutCompte statut;

    @Column(name = "date_inscription", nullable = false)
    private LocalDateTime dateInscription;

    @Embedded
    private Preferences preferences;

    @OneToMany(mappedBy = "utilisateur", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateAction ASC, id ASC")
    private List<ActionAdministration> journal = new ArrayList<>();

    protected Utilisateur() {
        // pour JPA
    }

    /** Crée un compte actif, avec les préférences par défaut et une première ligne de journal. */
    public static Utilisateur nouveau(String keycloakId, String nom, String prenom, String email,
                                      String telephone, Adresse adresse, TypeUtilisateur type, String auteur) {
        Utilisateur u = new Utilisateur();
        u.keycloakId = vide(keycloakId) ? null : keycloakId.trim();
        u.nom = nom;
        u.prenom = prenom;
        u.email = normaliserEmail(email);
        u.telephone = telephone;
        u.adresse = adresse;
        u.type = type;
        u.statut = StatutCompte.ACTIF;
        u.dateInscription = LocalDateTime.now();
        u.preferences = Preferences.parDefaut();
        u.journal.add(new ActionAdministration(u, "CREATION", "Type " + type, null, auteur));
        return u;
    }

    // ---------- règles métier ----------

    /** Un compte suspendu ou désactivé ne peut plus agir (adopter, donner, s'inscrire à une visite…). */
    public boolean estActif() {
        return statut == StatutCompte.ACTIF;
    }

    public void modifierProfil(String nom, String prenom, String email, String telephone, Adresse adresse) {
        verifierModifiable();
        this.nom = nom;
        this.prenom = prenom;
        this.email = normaliserEmail(email);
        this.telephone = telephone;
        this.adresse = adresse;
    }

    public void modifierPreferences(Preferences preferences) {
        verifierModifiable();
        this.preferences = preferences;
    }

    /**
     * Change le statut du compte si la transition est autorisée, et l'inscrit au journal.
     * @throws ConflitMetierException si la transition est interdite (409)
     */
    public ActionAdministration changerStatut(StatutCompte nouveau, String motif, String auteur) {
        if (!statut.peutPasserA(nouveau)) {
            throw new ConflitMetierException("Transition interdite : " + statut + " → " + nouveau);
        }
        if (nouveau != StatutCompte.ACTIF && vide(motif)) {
            throw new ConflitMetierException("Un motif est obligatoire pour " + nouveau);
        }
        ActionAdministration ligne = new ActionAdministration(this, nouveau.name(),
                statut + " → " + nouveau, motif, auteur);
        journal.add(ligne);
        statut = nouveau;
        return ligne;
    }

    public ActionAdministration changerType(TypeUtilisateur nouveau, String motif, String auteur) {
        verifierModifiable();
        if (nouveau == type) {
            throw new ConflitMetierException("L'utilisateur est déjà de type " + nouveau);
        }
        ActionAdministration ligne = new ActionAdministration(this, "CHANGEMENT_TYPE",
                type + " → " + nouveau, motif, auteur);
        journal.add(ligne);
        type = nouveau;
        return ligne;
    }

    /** Relie le profil à un compte Keycloak ; un profil ne peut être relié qu'une fois. */
    public void lierKeycloak(String keycloakId, String auteur) {
        if (this.keycloakId != null) {
            throw new ConflitMetierException("Ce profil est déjà relié à un compte Keycloak");
        }
        this.keycloakId = keycloakId.trim();
        journal.add(new ActionAdministration(this, "LIAISON_KEYCLOAK", null, null, auteur));
    }

    private void verifierModifiable() {
        if (statut == StatutCompte.DESACTIVE) {
            throw new ConflitMetierException("Un compte désactivé ne peut plus être modifié");
        }
    }

    private static boolean vide(String s) {
        return s == null || s.isBlank();
    }

    private static String normaliserEmail(String email) {
        return email == null ? null : email.trim().toLowerCase();
    }

    // ---------- accesseurs ----------

    public Long getId() { return id; }
    public String getKeycloakId() { return keycloakId; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public String getEmail() { return email; }
    public String getTelephone() { return telephone; }
    public Adresse getAdresse() { return adresse; }
    public TypeUtilisateur getType() { return type; }
    public StatutCompte getStatut() { return statut; }
    public LocalDateTime getDateInscription() { return dateInscription; }
    public Preferences getPreferences() { return preferences; }
    public List<ActionAdministration> getJournal() { return Collections.unmodifiableList(journal); }
}