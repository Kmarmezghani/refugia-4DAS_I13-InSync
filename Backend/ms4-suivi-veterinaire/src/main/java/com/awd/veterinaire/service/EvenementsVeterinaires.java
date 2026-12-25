package com.awd.veterinaire.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/** Les écouteurs synchrones écrivent dans la transaction métier. */
@Component
@RequiredArgsConstructor
public class EvenementsVeterinaires {
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final Clock horloge;

    private record Enveloppe(UUID eventId, String eventType, Instant occurredAt, Object data) {}

    @EventListener
    public void enregistrer(ConsultationEnregistree consultation) {
        ajouter("consultation.enregistree", consultation);
    }

    @EventListener
    public void enregistrer(RappelVaccination rappel) {
        ajouter("vaccination.rappel", rappel);
    }

    private void ajouter(String type, Object donnees) {
        Enveloppe evenement = new Enveloppe(UUID.randomUUID(), type, horloge.instant(), donnees);
        try {
            jdbc.update("insert into evenement_veterinaire (event_type, enveloppe) values (?, ?)",
                    type, mapper.writeValueAsString(evenement));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Impossible de sérialiser " + type, e);
        }
    }
}
