package com.awd.notifications.service;

import com.awd.notifications.dto.EventEnvelope;
import com.awd.notifications.entity.Notification;
import com.awd.notifications.repository.NotificationRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class CourrielVeterinaireTest {
    private final EmailService mail = mock(EmailService.class);
    private final NotificationRepository depot = mock(NotificationRepository.class);
    private final String adresse = "vet@example.org";
    private final String cle = "a".repeat(32);
    private HttpServer serveur;
    private NotificationService service;
    private volatile boolean accepte = true;

    @BeforeEach
    void preparer() throws IOException {
        serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serveur.createContext("/internal/ms4/preference-email", e -> {
            var h = e.getRequestHeaders();
            var comptes = Map.of("vet", adresse, "vet2", "second@example.org");
            String email = comptes.get(h.getFirst("X-MS4-Account"));
            if (!accepte || !cle.equals(h.getFirst("X-MS4-Mail-Key")) || email == null) {
                e.sendResponseHeaders(204, -1);
                e.close();
                return;
            }
            byte[] corps = email.getBytes();
            e.sendResponseHeaders(200, corps.length);
            try (var sortie = e.getResponseBody()) { sortie.write(corps); }
        });
        serveur.start();
        when(depot.save(any(Notification.class))).thenAnswer(i -> i.getArgument(0));
        service = new NotificationService(depot, mail, new CourrielVeterinaire(mail, cle,
                "http://127.0.0.1:" + serveur.getAddress().getPort()));
    }

    @AfterEach
    void fermer() { serveur.stop(0); }

    private EventEnvelope evenement(String type, String id) {
        return new EventEnvelope("evt", type, null, Map.of("responsableId", id, "email", "autre@example.org"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"consultation.enregistree", "vaccination.rappel"})
    void unSeulCourrielEtUneNotificationInterne(String type) {
        var evt = evenement(type, "vet");
        assertEquals(1, service.traiter(type, evt).size());
        when(depot.existsByEventIdAndCanalAndDestinataireIdAndRole(any(), any(), any(), any())).thenReturn(true);
        assertEquals(0, service.traiter(type, evt).size());
        verify(mail).envoyer(eq(adresse), anyString(), anyString());
        verifyNoMoreInteractions(mail);
    }

    @Test
    void aucunEnvoiPourUnCompteInconnuOuSansConsentement() {
        String type = "vaccination.rappel";
        service.traiter(type, evenement(type, "autre"));
        service.traiter(type, new EventEnvelope("ancien", type, null, Map.of()));
        service.traiter("animal.cree", evenement("animal.cree", "vet"));
        accepte = false;
        assertEquals(1, service.traiter(type, evenement(type, "vet")).size());
        verifyNoInteractions(mail);
    }

    @Test
    void chaqueCompteRecoitSonPropreCourriel() {
        service.traiter("consultation.enregistree", evenement("consultation.enregistree", "vet"));
        service.traiter("vaccination.rappel", evenement("vaccination.rappel", "vet2"));
        verify(mail).envoyer(eq(adresse), contains("consultation"), anyString());
        verify(mail).envoyer(eq("second@example.org"), contains("vaccination"), anyString());
        verifyNoMoreInteractions(mail);
    }

    @Test
    void panneSmtpSansEffetSurLaNotificationInterne() {
        doThrow(new IllegalStateException()).when(mail).envoyer(anyString(), anyString(), anyString());
        String type = "consultation.enregistree";
        assertEquals(1, service.traiter(type, evenement(type, "vet")).size());
        verify(mail).envoyer(eq(adresse), anyString(), anyString());
    }
}
