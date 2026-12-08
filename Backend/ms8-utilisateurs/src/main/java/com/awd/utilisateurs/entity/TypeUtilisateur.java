package com.awd.utilisateurs.entity;

/**
 * Type métier d'un utilisateur du refuge.
 * Les droits techniques (rôles) seront portés par Keycloak ; ce type décrit le profil.
 */
public enum TypeUtilisateur {
    ADOPTANT,
    FAMILLE_ACCUEIL,
    DONATEUR,
    BENEVOLE,
    PERSONNEL,
    ADMIN
}