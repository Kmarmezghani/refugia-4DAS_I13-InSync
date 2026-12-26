package com.awd.dons.consumer;

import com.awd.dons.common.config.RabbitMQConfig;
import com.awd.dons.event.EventEnvelope;
import com.awd.dons.service.ParrainageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Slf4j
@Component
@RequiredArgsConstructor
public class AdoptionListener {

    private final ObjectMapper objectMapper;
    private final ParrainageService parrainageService;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_ADOPTION_FINALISEE)
    public void adoptionFinalisee(Message message) {
        String json = new String(message.getBody(), StandardCharsets.UTF_8);
        log.info("Événement reçu [{}] : {}", RabbitMQConfig.CLE_ADOPTION_FINALISEE, json);
        try {
            EventEnvelope enveloppe = objectMapper.readValue(json, EventEnvelope.class);
            Object animalId = enveloppe.data() != null ? enveloppe.data().get("animalId") : null;
            if (animalId == null) {
                log.warn("AdoptionFinalisee sans animalId, message ignoré");
                return;
            }
            int termines = parrainageService.terminerPourAdoption(Long.valueOf(animalId.toString()));
            log.info("{} parrainage(s) terminé(s) pour l'animal {}", termines, animalId);
        } catch (Exception ex) {
            log.error("Message ignoré [{}] : {}", RabbitMQConfig.CLE_ADOPTION_FINALISEE, ex.getMessage());
        }
    }
}