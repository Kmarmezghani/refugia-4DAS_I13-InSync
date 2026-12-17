package com.awd.notifications.service;

import com.awd.notifications.common.exception.NotificationNonRenvoyableException;
import com.awd.notifications.common.exception.NotificationNotFoundException;
import com.awd.notifications.dto.EventEnvelope;
import com.awd.notifications.entity.Canal;
import com.awd.notifications.entity.Notification;
import com.awd.notifications.entity.StatutNotification;
import com.awd.notifications.repository.NotificationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mail.MailSendException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NotificationServiceTest {

    @Mock
    NotificationRepository repository;
    @Mock
    EmailService emailService;
    @InjectMocks
    NotificationService service;

    @BeforeEach
    void sauvegardeRenvoieLeMemeObjet() {
        when(repository.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));
    }

    private static EventEnvelope evenement(String type, Map<String, Object> data) {
        return new EventEnvelope("evt-1", type, "2026-12-17T10:00:00", data);
    }

    @Test
    void visiteCreeeAvecEmailEnvoieLeMailEtPasseEnEnvoyee() {
        EventEnvelope e = evenement("visite.creee", Map.of(
                "visiteId", 5, "visiteurId", "user-1", "animalId", 3,
                "date", "2026-12-20", "visiteurEmail", "a@b.tn"));

        List<Notification> resultat = service.traiter("visite.creee", e);

        assertThat(resultat).hasSize(1);
        Notification n = resultat.get(0);
        assertThat(n.getCanal()).isEqualTo(Canal.EMAIL);
        assertThat(n.getDestinataireId()).isEqualTo("user-1");
        assertThat(n.getStatut()).isEqualTo(StatutNotification.ENVOYEE);
        assertThat(n.getDateEnvoi()).isNotNull();
        verify(emailService).envoyer(eq("a@b.tn"), eq("Visite confirmée"), anyString());
    }

    @Test
    void sansAdresseEmailLaNotificationPasseEnEchec() {
        EventEnvelope e = evenement("visite.creee", Map.of(
                "visiteId", 5, "visiteurId", "user-1", "animalId", 3, "date", "2026-12-20"));

        List<Notification> resultat = service.traiter("visite.creee", e);

        assertThat(resultat).hasSize(1);
        assertThat(resultat.get(0).getStatut()).isEqualTo(StatutNotification.ECHEC);
        verifyNoInteractions(emailService);
    }

    @Test
    void echecDeLEnvoiMetLaNotificationEnEchec() {
        doThrow(new MailSendException("serveur indisponible"))
                .when(emailService).envoyer(anyString(), anyString(), anyString());
        EventEnvelope e = evenement("visite.annulee", Map.of(
                "visiteId", 5, "visiteurId", "user-1", "animalId", 3,
                "motif", "imprévu", "visiteurEmail", "a@b.tn"));

        List<Notification> resultat = service.traiter("visite.annulee", e);

        assertThat(resultat.get(0).getStatut()).isEqualTo(StatutNotification.ECHEC);
    }

    @Test
    void evenementDejaTraiteEstIgnore() {
        when(repository.existsByEventIdAndCanalAndDestinataireIdAndRole(any(), any(), any(), any()))
                .thenReturn(true);
        EventEnvelope e = evenement("visite.creee", Map.of(
                "visiteurId", "user-1", "visiteurEmail", "a@b.tn"));

        List<Notification> resultat = service.traiter("visite.creee", e);

        assertThat(resultat).isEmpty();
        verify(repository, never()).save(any());
        verifyNoInteractions(emailService);
    }

    @Test
    void evenementSansEventIdEstIgnore() {
        EventEnvelope e = new EventEnvelope(" ", "animal.cree", null, Map.of("nom", "Rex"));

        assertThat(service.traiter("animal.cree", e)).isEmpty();
        verify(repository, never()).save(any());
    }

    @Test
    void animalCreeProduitUneNotificationInterneDuPersonnel() {
        EventEnvelope e = evenement("animal.cree", Map.of("animalId", 1, "nom", "Rex", "espece", "CHIEN"));

        List<Notification> resultat = service.traiter("animal.cree", e);

        assertThat(resultat).hasSize(1);
        Notification n = resultat.get(0);
        assertThat(n.getCanal()).isEqualTo(Canal.INTERNE);
        assertThat(n.getRole()).isEqualTo("PERSONNEL");
        assertThat(n.getDestinataireId()).isNull();
        assertThat(n.getStatut()).isEqualTo(StatutNotification.ENVOYEE);
        verifyNoInteractions(emailService);
    }

    @Test
    void evenementAnnuleProduitUneNotificationParParticipant() {
        EventEnvelope e = evenement("evenement.annule", Map.of(
                "evenementId", 9, "titre", "Journée portes ouvertes", "date", "2026-12-24",
                "participantIds", List.of("u1", "u2")));

        List<Notification> resultat = service.traiter("evenement.annule", e);

        assertThat(resultat).extracting(Notification::getDestinataireId).containsExactly("u1", "u2");
    }

    @Test
    void evenementAnnuleUtiliseLesAdressesConnuesDesParticipants() {
        EventEnvelope e = evenement("evenement.annule", Map.of(
                "evenementId", 9, "titre", "Journée portes ouvertes", "date", "2026-12-24",
                "participantIds", List.of("u1", "u2"),
                "participantEmails", Map.of("u1", "u1@mail.tn")));

        List<Notification> resultat = service.traiter("evenement.annule", e);

        assertThat(resultat).hasSize(2);
        assertThat(resultat.get(0).getStatut()).isEqualTo(StatutNotification.ENVOYEE);
        assertThat(resultat.get(1).getStatut()).isEqualTo(StatutNotification.ECHEC);
        verify(emailService).envoyer(eq("u1@mail.tn"), eq("Événement annulé"), anyString());
    }

    @Test
    void cleDeRoutageInconnueNeProduitRien() {
        assertThat(service.traiter("inconnu.truc", evenement("inconnu.truc", Map.of()))).isEmpty();
    }

    @Test
    void renvoyerUneNotificationEnEchecLEnvoieEtLaPasseEnEnvoyee() {
        Notification n = Notification.builder().id("n1").canal(Canal.EMAIL)
                .destinataireEmail("a@b.tn").titre("Sujet").message("Texte")
                .statut(StatutNotification.ECHEC).build();
        when(repository.findById("n1")).thenReturn(Optional.of(n));

        Notification resultat = service.renvoyer("n1");

        assertThat(resultat.getStatut()).isEqualTo(StatutNotification.ENVOYEE);
        verify(emailService).envoyer("a@b.tn", "Sujet", "Texte");
    }

    @Test
    void renvoyerUneNotificationDejaEnvoyeeEstRefuse() {
        Notification n = Notification.builder().id("n1").statut(StatutNotification.ENVOYEE).build();
        when(repository.findById("n1")).thenReturn(Optional.of(n));

        assertThatThrownBy(() -> service.renvoyer("n1"))
                .isInstanceOf(NotificationNonRenvoyableException.class);
        verifyNoInteractions(emailService);
    }

    @Test
    void renvoyerUneNotificationInconnueDonne404() {
        when(repository.findById("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.renvoyer("x"))
                .isInstanceOf(NotificationNotFoundException.class);
    }
}
