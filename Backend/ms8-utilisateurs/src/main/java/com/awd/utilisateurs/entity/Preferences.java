package com.awd.utilisateurs.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Préférences de l'utilisateur, stockées dans la table utilisateur.
 * MS7 (notifications) pourra les consulter pour choisir le canal.
 */
@Embeddable
public class Preferences {

    @Column(name = "pref_notifications_email", nullable = false)
    private boolean notificationsEmail;

    @Column(name = "pref_notifications_sms", nullable = false)
    private boolean notificationsSms;

    @Column(name = "pref_newsletter", nullable = false)
    private boolean newsletter;

    @Column(name = "pref_langue", nullable = false, length = 5)
    private String langue;

    protected Preferences() {
        // pour JPA
    }

    public Preferences(boolean notificationsEmail, boolean notificationsSms, boolean newsletter, String langue) {
        this.notificationsEmail = notificationsEmail;
        this.notificationsSms = notificationsSms;
        this.newsletter = newsletter;
        this.langue = (langue == null || langue.isBlank()) ? "fr" : langue;
    }

    /** Valeurs à la création d'un compte : e-mails oui, SMS et newsletter non, français. */
    public static Preferences parDefaut() {
        return new Preferences(true, false, false, "fr");
    }

    public boolean isNotificationsEmail() { return notificationsEmail; }
    public boolean isNotificationsSms() { return notificationsSms; }
    public boolean isNewsletter() { return newsletter; }
    public String getLangue() { return langue; }
}