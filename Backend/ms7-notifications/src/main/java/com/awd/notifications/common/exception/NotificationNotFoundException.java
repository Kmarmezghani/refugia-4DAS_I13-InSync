package com.awd.notifications.common.exception;

public class NotificationNotFoundException extends RuntimeException {

    public NotificationNotFoundException(String id) {
        super("Notification introuvable : " + id);
    }
}