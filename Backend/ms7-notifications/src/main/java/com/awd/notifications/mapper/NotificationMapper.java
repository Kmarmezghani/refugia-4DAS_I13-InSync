package com.awd.notifications.mapper;

import com.awd.notifications.dto.NotificationResponse;
import com.awd.notifications.entity.Notification;

public final class NotificationMapper {

    private NotificationMapper() {
    }

    public static NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getEventId(),
                n.getTypeEvenement(),
                n.getDestinataireId(),
                n.getDestinataireEmail(),
                n.getRole(),
                n.getCanal(),
                n.getTitre(),
                n.getMessage(),
                n.getStatut(),
                n.getDateCreation(),
                n.getDateEnvoi());
    }
}