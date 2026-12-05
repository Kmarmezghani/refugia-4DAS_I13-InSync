package com.awd.notifications.dto;

import com.awd.notifications.entity.Canal;
import com.awd.notifications.entity.StatutNotification;

import java.time.LocalDateTime;

public record NotificationResponse(
        String id,
        String eventId,
        String typeEvenement,
        String destinataireId,
        String destinataireEmail,
        String role,
        Canal canal,
        String titre,
        String message,
        StatutNotification statut,
        LocalDateTime dateCreation,
        LocalDateTime dateEnvoi) {
}