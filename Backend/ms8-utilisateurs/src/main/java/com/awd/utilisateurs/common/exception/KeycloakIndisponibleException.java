package com.awd.utilisateurs.common.exception;

/** Keycloak ne repond pas ou refuse MS8 : renvoye en 503 Service Unavailable. */
public class KeycloakIndisponibleException extends RuntimeException {

    public KeycloakIndisponibleException(String message, Throwable cause) {
        super(message, cause);
    }
}
