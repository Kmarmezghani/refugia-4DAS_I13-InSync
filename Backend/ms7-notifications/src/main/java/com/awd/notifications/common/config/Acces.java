package com.awd.notifications.common.config;

import com.awd.notifications.entity.Notification;
import com.awd.notifications.repository.NotificationRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/** Regle "son destinataire seulement", utilisee dans @PreAuthorize. */
@Component("acces")
public class Acces {

    private static final String ROLE_PERSONNEL = "ROLE_PERSONNEL";

    private final NotificationRepository repository;

    public Acces(NotificationRepository repository) {
        this.repository = repository;
    }

    /**
     * authentication.getName() est le "sub" du token, c'est-a-dire le keycloakId.
     * Une notification inconnue est laissee passer : le service repond alors 404.
     */
    public boolean monNotification(String id, Authentication authentication) {
        return repository.findById(id)
                .map(n -> estPourMoi(n, authentication))
                .orElse(true);
    }

    private boolean estPourMoi(Notification n, Authentication authentication) {
        if (n.getDestinataireId() != null) {
            return authentication.getName().equals(n.getDestinataireId());
        }
        // notification interne adressee a tout le personnel
        return "PERSONNEL".equals(n.getRole()) && estPersonnel(authentication);
    }

    public static boolean estPersonnel(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> ROLE_PERSONNEL.equals(a.getAuthority()));
    }
}
