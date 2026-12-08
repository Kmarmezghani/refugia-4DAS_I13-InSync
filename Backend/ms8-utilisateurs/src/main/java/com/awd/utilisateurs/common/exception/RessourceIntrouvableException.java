package com.awd.utilisateurs.common.exception;

/** Ressource absente : renvoyée en 404 Not Found. */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String message) {
        super(message);
    }

    public static RessourceIntrouvableException utilisateur(Long id) {
        return new RessourceIntrouvableException("Utilisateur " + id + " introuvable");
    }
}