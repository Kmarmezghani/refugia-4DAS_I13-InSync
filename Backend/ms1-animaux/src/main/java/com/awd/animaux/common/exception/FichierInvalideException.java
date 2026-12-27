package com.awd.animaux.common.exception;

/** Fichier refuse (vide, mauvais format, contenu qui n'est pas une image) : renvoye en 400. */
public class FichierInvalideException extends RuntimeException {

    public FichierInvalideException(String message) {
        super(message);
    }
}