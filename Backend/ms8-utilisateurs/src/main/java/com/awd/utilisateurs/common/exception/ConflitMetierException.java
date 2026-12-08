package com.awd.utilisateurs.common.exception;

/** Règle métier non respectée : renvoyée en 409 Conflict. */
public class ConflitMetierException extends RuntimeException {

    public ConflitMetierException(String message) {
        super(message);
    }
}