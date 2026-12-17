package com.awd.notifications.service;

import com.awd.notifications.common.exception.NotificationNonRenvoyableException;
import com.awd.notifications.common.exception.NotificationNotFoundException;
import com.awd.notifications.dto.EventEnvelope;
import com.awd.notifications.entity.Canal;
import com.awd.notifications.entity.Notification;
import com.awd.notifications.entity.StatutNotification;
import com.awd.notifications.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;
    private final EmailService emailService;
    private final Environment environment;

    /** Crée et enregistre les notifications d'un événement. Retourne celles qui sont nouvelles. */
    public List<Notification> traiter(String cle, EventEnvelope e) {
        List<Notification> enregistrees = new ArrayList<>();
        if (e.eventId() == null || e.eventId().isBlank()) {
            log.warn("Événement sans eventId ignoré (clé {})", cle);
            return enregistrees;
        }
        Map<String, Object> d = e.data() == null ? Map.of() : e.data();

        for (Notification n : construire(cle, e, d)) {
            boolean dejaTraite = repository.existsByEventIdAndCanalAndDestinataireIdAndRole(
                    n.getEventId(), n.getCanal(), n.getDestinataireId(), n.getRole());
            if (dejaTraite) {
                log.info("Déjà traité, ignoré : {} ({})", e.eventId(), n.getCanal());
                continue;
            }
            try {
                Notification sauvee = repository.save(n);
                livrer(sauvee);
                enregistrees.add(sauvee);
                log.info("Notification enregistrée : {} -> {} ({})",
                        cle, n.getDestinataireId() != null ? n.getDestinataireId() : n.getRole(), n.getCanal());
            } catch (DuplicateKeyException ex) {
                log.info("Doublon détecté, ignoré : {}", e.eventId());
            }
        }
        return enregistrees;
    }

    private List<Notification> construire(String cle, EventEnvelope e, Map<String, Object> d) {
        List<Notification> l = new ArrayList<>();
        switch (cle) {
            case "animal.cree" -> l.add(personnel(e, "Nouvel animal enregistré",
                    "Nouvel animal : " + s(d, "nom") + " (" + s(d, "espece") + ")."));

            case "animal.statut.modifie" -> l.add(personnel(e, "Changement de statut d'un animal",
                    "Animal n°" + s(d, "animalId") + " : " + s(d, "ancienStatut") + " -> " + s(d, "nouveauStatut") + "."));

            case "demande.creee" -> l.add(email(e, s(d, "clientId"), opt(d, "clientEmail"),
                    "Demande d'adoption reçue",
                    "Votre demande d'adoption pour l'animal n°" + s(d, "animalId") + " a bien été reçue."));

            case "demande.acceptee" -> l.add(email(e, s(d, "clientId"), opt(d, "clientEmail"),
                    "Demande d'adoption acceptée",
                    "Bonne nouvelle : votre demande pour l'animal n°" + s(d, "animalId") + " a été acceptée."));

            case "demande.refusee" -> l.add(email(e, s(d, "clientId"), opt(d, "clientEmail"),
                    "Demande d'adoption refusée",
                    "Votre demande pour l'animal n°" + s(d, "animalId") + " a été refusée. Motif : " + s(d, "motifRefus") + "."));

            case "adoption.finalisee" -> l.add(email(e, s(d, "clientId"), opt(d, "clientEmail"),
                    "Félicitations pour votre adoption !",
                    "L'adoption de l'animal n°" + s(d, "animalId") + " est finalisée. Merci pour votre geste."));

            case "placement.cree" -> {
                l.add(email(e, s(d, "familleId"), opt(d, "familleEmail"),
                        "Placement d'un animal",
                        "L'animal n°" + s(d, "animalId") + " vous est confié du " + s(d, "dateDebut")
                                + " au " + s(d, "dateFinPrevue") + "."));
                l.add(personnel(e, "Placement créé",
                        "Animal n°" + s(d, "animalId") + " placé chez la famille n°" + s(d, "familleId") + "."));
            }

            case "placement.termine" -> {
                l.add(email(e, s(d, "familleId"), opt(d, "familleEmail"),
                        "Fin de placement",
                        "Le placement de l'animal n°" + s(d, "animalId") + " est terminé. Motif : " + s(d, "motif") + "."));
                l.add(personnel(e, "Placement terminé",
                        "Animal n°" + s(d, "animalId") + " : fin de placement (" + s(d, "motif") + ")."));
            }

            case "vaccination.rappel" -> l.add(personnel(e, "Rappel de vaccin",
                    "Animal n°" + s(d, "animalId") + " : vaccin " + s(d, "vaccin") + " à renouveler avant le " + s(d, "dateRappel") + "."));

            case "consultation.enregistree" -> l.add(personnel(e, "Nouvelle consultation",
                    "Consultation n°" + s(d, "consultationId") + " enregistrée pour l'animal n°" + s(d, "animalId") + "."));

            case "don.valide" -> l.add(email(e, s(d, "donateurId"), opt(d, "donateurEmail"),
                    "Merci pour votre don",
                    "Votre don de " + s(d, "montant") + " a été validé. Reçu n° " + s(d, "numeroRecu") + "."));

            case "parrainage.cree" -> l.add(email(e, s(d, "donateurId"), opt(d, "donateurEmail"),
                    "Parrainage confirmé",
                    "Merci de parrainer l'animal n°" + s(d, "animalId") + " (" + s(d, "montantMensuel") + " par mois)."));

            case "parrainage.termine" -> l.add(email(e, s(d, "donateurId"), opt(d, "donateurEmail"),
                    "Fin de parrainage",
                    "Votre parrainage de l'animal n°" + s(d, "animalId") + " est terminé. Motif : " + s(d, "motif") + "."));

            case "visite.creee" -> l.add(email(e, s(d, "visiteurId"), opt(d, "visiteurEmail"),
                    "Visite confirmée",
                    "Votre visite de l'animal n°" + s(d, "animalId") + " est confirmée pour le " + s(d, "date") + "."));

            case "visite.annulee" -> l.add(email(e, s(d, "visiteurId"), opt(d, "visiteurEmail"),
                    "Visite annulée",
                    "Votre visite de l'animal n°" + s(d, "animalId") + " a été annulée. Motif : " + s(d, "motif") + "."));

            case "evenement.annule" -> {
                Object ids = d.get("participantIds");
                if (ids instanceof List<?> liste) {
                    for (Object id : liste) {
                        l.add(email(e, String.valueOf(id), null,
                                "Événement annulé",
                                "L'événement « " + s(d, "titre") + " » du " + s(d, "date") + " est annulé."));
                    }
                }
            }

            case "liste-attente.promue" -> l.add(email(e, s(d, "participantId"), opt(d, "participantEmail"),
                    "Une place s'est libérée",
                    "Vous avez obtenu une place pour l'événement « " + s(d, "titre") + " »."));

            default -> log.warn("Clé de routage inconnue : {}", cle);
        }
        return l;
    }

    /** Renvoie une notification en ECHEC (ADMIN). Les autres statuts sont refusés (409). */
    public Notification renvoyer(String id) {
        Notification n = repository.findById(id).orElseThrow(() -> new NotificationNotFoundException(id));
        if (n.getStatut() != StatutNotification.ECHEC) {
            throw new NotificationNonRenvoyableException(id, String.valueOf(n.getStatut()));
        }
        livrer(n);
        return n;
    }

    /** Envoie la notification selon son canal et met à jour son statut. */
    private void livrer(Notification n) {
        if (n.getCanal() == Canal.INTERNE) {
            marquerEnvoyee(n);
            return;
        }
        if ((n.getDestinataireEmail() == null || n.getDestinataireEmail().isBlank()) && n.getDestinataireId() != null) {
            // TEMPORAIRE (tests) : e-mail par défaut d'un utilisateur, défini dans application.properties
            String emailTest = environment.getProperty("notifications.test-emails." + n.getDestinataireId());
            if (emailTest != null && !emailTest.isBlank()) {
                n.setDestinataireEmail(emailTest);
            }
        }
        if (n.getDestinataireEmail() == null || n.getDestinataireEmail().isBlank()) {
            log.warn("Pas d'adresse e-mail pour {} : notification en ECHEC", n.getDestinataireId());
            marquerEchec(n);
            return;
        }
        try {
            emailService.envoyer(n.getDestinataireEmail(), n.getTitre(), n.getMessage());
            marquerEnvoyee(n);
        } catch (Exception ex) {
            log.error("Échec d'envoi de l'e-mail à {} : {}", n.getDestinataireEmail(), ex.getMessage());
            marquerEchec(n);
        }
    }

    private void marquerEnvoyee(Notification n) {
        n.setStatut(StatutNotification.ENVOYEE);
        n.setDateEnvoi(LocalDateTime.now());
        repository.save(n);
    }

    private void marquerEchec(Notification n) {
        n.setStatut(StatutNotification.ECHEC);
        repository.save(n);
    }

    // ----- outils -----

    private Notification personnel(EventEnvelope e, String titre, String message) {
        Notification n = base(e, Canal.INTERNE, titre, message);
        n.setRole("PERSONNEL");
        return n;
    }

    private Notification email(EventEnvelope e, String destinataireId, String destinataireEmail,
                               String titre, String message) {
        Notification n = base(e, Canal.EMAIL, titre, message);
        n.setDestinataireId(destinataireId);
        n.setDestinataireEmail(destinataireEmail);
        return n;
    }

    private Notification base(EventEnvelope e, Canal canal, String titre, String message) {
        return Notification.builder()
                .eventId(e.eventId())
                .typeEvenement(e.eventType())
                .canal(canal)
                .titre(titre)
                .message(message)
                .statut(StatutNotification.EN_ATTENTE)
                .dateCreation(LocalDateTime.now())
                .build();
    }

    private String s(Map<String, Object> d, String cle) {
        return Objects.toString(d.get(cle), "");
    }

    private String opt(Map<String, Object> d, String cle) {
        Object v = d.get(cle);
        return (v == null || v.toString().isBlank()) ? null : v.toString();
    }
}