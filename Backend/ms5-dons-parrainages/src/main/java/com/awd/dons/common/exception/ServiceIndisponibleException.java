package com.awd.dons.common.exception;

/** Un microservice appelé est en panne (après les essais du retry, ou circuit ouvert) → 503. */
public class ServiceIndisponibleException extends RuntimeException {

    public ServiceIndisponibleException(String message) {
        super(message);
    }
}