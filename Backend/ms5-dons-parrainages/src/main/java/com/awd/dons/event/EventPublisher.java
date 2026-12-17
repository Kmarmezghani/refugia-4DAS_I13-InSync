package com.awd.dons.event;

import com.awd.dons.common.config.RabbitMQConfig;
import com.awd.dons.entity.Don;
import com.awd.dons.entity.Paiement;
import com.awd.dons.entity.Parrainage;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public void donValide(Don don, Paiement paiement) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("donId", don.getId());
        data.put("donateurId", don.getDonateurId());
        data.put("animalId", don.getAnimalId());
        data.put("montant", don.getMontant());
        data.put("paiementId", paiement.getId());
        data.put("modePaiement", paiement.getModePaiement());
        publier(RabbitMQConfig.CLE_DON_VALIDE, "DonValide", data);
    }

    public void parrainageCree(Parrainage p) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("parrainageId", p.getId());
        data.put("donateurId", p.getDonateurId());
        data.put("animalId", p.getAnimalId());
        data.put("montantMensuel", p.getMontantMensuel());
        data.put("dateDebut", String.valueOf(p.getDateDebut()));
        publier(RabbitMQConfig.CLE_PARRAINAGE_CREE, "ParrainageCree", data);
    }

    public void parrainageTermine(Parrainage p) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("parrainageId", p.getId());
        data.put("donateurId", p.getDonateurId());
        data.put("animalId", p.getAnimalId());
        data.put("dateFin", String.valueOf(p.getDateFin()));
        publier(RabbitMQConfig.CLE_PARRAINAGE_TERMINE, "ParrainageTermine", data);
    }

    private void publier(String cle, String type, Map<String, Object> data) {
        try {
            EventEnvelope enveloppe = new EventEnvelope(
                    UUID.randomUUID().toString(),
                    type,
                    Instant.now().toString(),
                    data);
            String json = objectMapper.writeValueAsString(enveloppe);
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, cle, json);
            log.info("Événement publié [{}] : {}", cle, json);
        } catch (Exception ex) {
            log.error("Échec de publication [{}] : {}", cle, ex.getMessage());
        }
    }
}