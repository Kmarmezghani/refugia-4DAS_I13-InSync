package com.awd.notifications.repository;

import com.awd.notifications.entity.Canal;
import com.awd.notifications.entity.Notification;
import com.awd.notifications.entity.StatutNotification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

public interface NotificationRepository extends MongoRepository<Notification, String> {

    // Idempotence
    boolean existsByEventIdAndCanalAndDestinataireIdAndRole(
            String eventId, Canal canal, String destinataireId, String role);

    // Notifications d'un client
    Page<Notification> findByDestinataireId(String destinataireId, Pageable pageable);

    Page<Notification> findByDestinataireIdAndStatut(
            String destinataireId, StatutNotification statut, Pageable pageable);

    // Notifications d'un membre du personnel : les siennes + celles adressées au rôle PERSONNEL
    Page<Notification> findByDestinataireIdOrRole(String destinataireId, String role, Pageable pageable);

    @Query("{ '$and': [ { '$or': [ { 'destinataireId': ?0 }, { 'role': ?1 } ] }, { 'statut': ?2 } ] }")
    Page<Notification> findDuPersonnelParStatut(
            String destinataireId, String role, StatutNotification statut, Pageable pageable);
}