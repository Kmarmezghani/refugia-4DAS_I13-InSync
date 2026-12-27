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
    private final String compte;
    private final String adresse;
    private final String cle;
    private final String ms8;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();

    public CourrielVeterinaire(EmailService mail, @Value("${ms4.mail.compte:}") String compte,
            @Value("${ms4.mail.adresse:}") String adresse, @Value("${ms4.mail.cle:}") String cle,
            @Value("${ms4.mail.ms8:http://localhost:8090}") String ms8) {
        this.mail = mail;
        this.compte = compte.trim();
        this.adresse = adresse.trim();
        this.cle = cle;
        this.ms8 = ms8;
    }

    // Le message RabbitMQ ne peut choisir ni l'adresse ni le contenu du courriel.
    void envoyer(String type, EventEnvelope evenement) {
        if (compte.isBlank() || cle.length() < 32 || !adresse.matches("[^\\s,;<>@]+@[^\\s,;<>@]+")
                || !type.equals(evenement.eventType()) || evenement.data() == null
                || !compte.equals(evenement.data().get("responsableId"))) return;
        try {
            var requete = HttpRequest.newBuilder(URI.create(ms8 + "/internal/ms4/preference-email"))
                    .timeout(Duration.ofSeconds(3)).header("X-MS4-Mail-Key", cle)
                    .header("X-MS4-Account", compte).header("X-MS4-Address", adresse).GET().build();
            var reponse = client.send(requete, HttpResponse.BodyHandlers.ofString());
            if (reponse.statusCode() != 200 || !"true".equals(reponse.body())) return;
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
