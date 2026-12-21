package com.awd.notifications.common.exception;

public class NotificationNonRenvoyableException extends RuntimeException {

    public NotificationNonRenvoyableException(String id, String statut) {
        super("Seules les notifications en ECHEC peuvent être renvoyées (" + id + " est " + statut + ")");
    }
}
