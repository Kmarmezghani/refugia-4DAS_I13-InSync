package com.awd.visites.event;

import com.awd.visites.common.config.RabbitMQConfig;
import com.awd.visites.service.VisiteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class AnimalEventListener {

    private final VisiteService visiteService;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_STATUT_ANIMAL)
    public void onAnimalStatutModifie(EventEnvelope event) {
        Map<String, Object> data = event.data();
        Long animalId = ((Number) data.get("animalId")).longValue();
        String nouveauStatut = String.valueOf(data.get("nouveauStatut"));
        log.info("Événement reçu : {} (eventId={}) animalId={} -> {}",
                event.eventType(), event.eventId(), animalId, nouveauStatut);

        if (!"DISPONIBLE".equals(nouveauStatut)) {
            // Rejouer le même événement ne change rien : les visites déjà annulées sont ignorées
            visiteService.annulerVisitesAVenir(animalId, "Animal plus disponible (" + nouveauStatut + ")");
        }
    }
}