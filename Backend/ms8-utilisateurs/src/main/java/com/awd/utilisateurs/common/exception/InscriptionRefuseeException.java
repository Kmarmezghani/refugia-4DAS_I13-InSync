package com.awd.utilisateurs.common.exception;

/** Demande d'inscription refusee : renvoyee en 400 Bad Request. */
public class InscriptionRefuseeException extends RuntimeException {

    public InscriptionRefuseeException(String message) {
        super(message);
    }
}
