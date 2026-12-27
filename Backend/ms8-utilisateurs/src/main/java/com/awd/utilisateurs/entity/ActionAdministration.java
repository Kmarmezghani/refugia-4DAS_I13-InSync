package com.awd.utilisateurs.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Journal des actions d'administration sur un compte (création, suspension, réactivation,
 * désactivation, changement de type, liaison Keycloak). Sert à la traçabilité.
 */
@Entity
@Table(name = "action_administration")
public class ActionAdministration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id", nullable = false)
    private Utilisateur utilisateur;

    @Column(nullable = false, length = 30)
    private String action;

    @Column(length = 255)
    private String detail;

    @Column(length = 255)
    private String motif;

    /** Qui a fait l'action : keycloakId de l'admin connecte, ou "SYSTEME" pour une inscription publique. */
    @Column(nullable = false, length = 64)
    private String auteur;

    @Column(name = "date_action", nullable = false)
    private LocalDateTime dateAction;

    protected ActionAdministration() {
        // pour JPA
    }

    public ActionAdministration(Utilisateur utilisateur, String action, String detail, String motif, String auteur) {
        this.utilisateur = utilisateur;
        this.action = action;
        this.detail = detail;
        this.motif = motif;
        this.auteur = (auteur == null || auteur.isBlank()) ? "SYSTEME" : auteur;
        this.dateAction = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Utilisateur getUtilisateur() { return utilisateur; }
    public String getAction() { return action; }
    public String getDetail() { return detail; }
    public String getMotif() { return motif; }
    public String getAuteur() { return auteur; }
    public LocalDateTime getDateAction() { return dateAction; }
}