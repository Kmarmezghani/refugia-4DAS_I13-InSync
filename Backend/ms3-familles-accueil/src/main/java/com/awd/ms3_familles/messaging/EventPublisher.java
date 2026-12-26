package com.awd.ms3_familles.messaging;

import com.awd.ms3_familles.entity.FamilleAccueil;
import com.awd.ms3_familles.entity.Placement;
import com.awd.ms3_familles.enums.IssuePlacement;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class EventPublisher {

    private final RabbitTemplate rabbit;

    public EventPublisher(RabbitTemplate rabbit) {
        this.rabbit = rabbit;
    }

    public void placementCree(Placement p) {
        Map<String, Object> data = base(p);
        data.put("dateDebut", p.getDateDebut().toString());
        data.put("dateFinPrevue", p.getDateFinPrevue().toString());
        send("placement.cree", "PlacementCréé", data);
    }

    public void placementTermine(Placement p) {
        Map<String, Object> data = base(p);
        String motif = p.getIssue() == IssuePlacement.RETOUR_AU_REFUGE
                ? "RETOUR_REFUGE" : p.getIssue().name(); // name used in the document
        data.put("motif", motif);
        send("placement.termine", "PlacementTerminé", data);
    }
    private Map<String, Object> base(Placement p) {
        Map<String, Object> data = new HashMap<>();
        FamilleAccueil f = p.getFamille();
        data.put("placementId", p.getId());
        data.put("animalId", p.getAnimalId());
        data.put("familleId", f.getKeycloakId() != null ? f.getKeycloakId() : String.valueOf(f.getId()));
        data.put("familleEmail", f.getEmail());
        return data;
    }

    private void send(String key, String type, Map<String, Object> data) {
        Map<String, Object> event = Map.of(
                "eventId", UUID.randomUUID().toString(),
                "eventType", type,
                "occurredAt", Instant.now().toString(),
                "data", data);
        try {
            rabbit.convertAndSend("refuge.events", key, event);
        } catch (AmqpException e) { // RabbitMQ down: keep the placement
            System.err.println("Event not sent: " + type + " - " + e.getMessage());
        }
    }
}