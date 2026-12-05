package com.awd.notifications.repository;

import com.awd.notifications.entity.Canal;
import com.awd.notifications.entity.Notification;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationRepository extends MongoRepository<Notification, String> {

    boolean existsByEventIdAndCanalAndDestinataireIdAndRole(
            String eventId, Canal canal, String destinataireId, String role);
}
