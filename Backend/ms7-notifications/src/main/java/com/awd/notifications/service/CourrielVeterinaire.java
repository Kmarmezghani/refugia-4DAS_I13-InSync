package com.awd.notifications.service;

import com.awd.notifications.dto.EventEnvelope;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Slf4j
@Service
public class CourrielVeterinaire {
    private final EmailService mail;
    private final String cle;
    private final String ms8;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

    public CourrielVeterinaire(EmailService mail, @Value("${notifications.service-key:}") String cle,
            @Value("${notifications.ms8:http://localhost:8090}") String ms8) {
        this.mail = mail;
        this.cle = cle;
        this.ms8 = ms8;
    }

    // Le message RabbitMQ ne peut choisir ni l'adresse ni le contenu du courriel.
    void envoyer(String type, EventEnvelope evenement) {
        if (cle.length() < 32 || !type.equals(evenement.eventType()) || evenement.data() == null
                || !(evenement.data().get("responsableId") instanceof String compte)
                || compte.isBlank()) return;
        try {
            var requete = HttpRequest.newBuilder(URI.create(ms8 + "/internal/ms4/preference-email"))
                    .timeout(Duration.ofSeconds(3)).header("X-MS4-Mail-Key", cle)
                    .header("X-MS4-Account", compte).GET().build();
            var reponse = client.send(requete, HttpResponse.BodyHandlers.ofString());
            if (reponse.statusCode() != 200) return;
            String adresse = reponse.body();
            if (!adresse.matches("[^\\s,;<>@]+@[^\\s,;<>@]+")) return;
            switch (type) {
                case "consultation.enregistree" -> mail.envoyer(adresse, "Refugia · Nouvelle consultation",
                        "Votre consultation a été enregistrée. Retrouvez le dossier dans Refugia.");
                case "vaccination.rappel" -> mail.envoyer(adresse, "Refugia · Rappel de vaccination",
                        "Un rappel de vaccination est prévu. Consultez les rappels dans Refugia.");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException | RuntimeException ex) {
            log.warn("Courriel vétérinaire non envoyé pour {} ({})", evenement.eventId(), ex.getClass().getSimpleName());
        }
    }
}
