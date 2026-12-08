package com.awd.notifications.service;

import com.awd.notifications.common.exception.NotificationNotFoundException;
import com.awd.notifications.entity.Notification;
import com.awd.notifications.entity.StatutNotification;
import com.awd.notifications.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationQueryService {

    private static final String ROLE_PERSONNEL = "PERSONNEL";

    private final NotificationRepository repository;

    /** Liste complète (ADMIN), filtrable par type d'événement et par statut. */
    public Page<Notification> lister(String type, StatutNotification statut, int page, int size) {
        Notification filtre = new Notification();
        filtre.setTypeEvenement(type);
        filtre.setStatut(statut);
        return repository.findAll(Example.of(filtre), pagination(page, size));
    }

    public Notification trouver(String id) {
        return repository.findById(id).orElseThrow(() -> new NotificationNotFoundException(id));
    }

    /** Passe une notification à LUE (sans effet si elle l'est déjà). */
    public Notification marquerLue(String id) {
        Notification n = trouver(id);
        if (n.getStatut() != StatutNotification.LUE) {
            n.setStatut(StatutNotification.LUE);
            repository.save(n);
        }
        return n;
    }

    /** Mes notifications. Le personnel voit aussi celles adressées au rôle PERSONNEL. */
    public Page<Notification> mesNotifications(String userId, boolean personnel,
                                               StatutNotification statut, int page, int size) {
        Pageable pageable = pagination(page, size);
        if (personnel) {
            return statut == null
                    ? repository.findByDestinataireIdOrRole(userId, ROLE_PERSONNEL, pageable)
                    : repository.findDuPersonnelParStatut(userId, ROLE_PERSONNEL, statut, pageable);
        }
        return statut == null
                ? repository.findByDestinataireId(userId, pageable)
                : repository.findByDestinataireIdAndStatut(userId, statut, pageable);
    }

    private Pageable pagination(int page, int size) {
        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "dateCreation"));
    }
}