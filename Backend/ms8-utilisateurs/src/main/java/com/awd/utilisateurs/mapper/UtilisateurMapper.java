package com.awd.utilisateurs.mapper;

import com.awd.utilisateurs.dto.*;
import com.awd.utilisateurs.entity.ActionAdministration;
import com.awd.utilisateurs.entity.Adresse;
import com.awd.utilisateurs.entity.Preferences;
import com.awd.utilisateurs.entity.Utilisateur;

/** Conversions entité ↔ DTO : l'API n'expose jamais directement les entités JPA. */
public final class UtilisateurMapper {

    private UtilisateurMapper() {
    }

    public static UtilisateurResponse toResponse(Utilisateur u) {
        return new UtilisateurResponse(u.getId(), u.getKeycloakId(), u.getNom(), u.getPrenom(), u.getEmail(),
                u.getTelephone(), toDto(u.getAdresse()), u.getType(), u.getStatut(), u.getDateInscription(),
                toDto(u.getPreferences()));
    }

    public static UtilisateurResume toResume(Utilisateur u) {
        return new UtilisateurResume(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), u.getType(), u.getStatut());
    }

    public static ActionResponse toResponse(ActionAdministration a) {
        return new ActionResponse(a.getId(), a.getAction(), a.getDetail(), a.getMotif(), a.getAuteur(),
                a.getDateAction());
    }

    public static AdresseDto toDto(Adresse a) {
        return a == null ? null : new AdresseDto(a.getRue(), a.getCodePostal(), a.getVille(), a.getPays());
    }

    public static PreferencesDto toDto(Preferences p) {
        return p == null ? null
                : new PreferencesDto(p.isNotificationsEmail(), p.isNotificationsSms(), p.isNewsletter(), p.getLangue());
    }

    public static Adresse toEntity(AdresseDto d) {
        return d == null ? null : new Adresse(d.rue(), d.codePostal(), d.ville(), d.pays());
    }

    public static Preferences toEntity(PreferencesDto d) {
        return new Preferences(d.notificationsEmail(), d.notificationsSms(), d.newsletter(), d.langue());
    }
}