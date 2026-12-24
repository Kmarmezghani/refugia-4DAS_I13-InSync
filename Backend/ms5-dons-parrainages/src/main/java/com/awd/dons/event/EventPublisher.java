package com.awd.dons.event;

import com.awd.dons.common.config.RabbitMQConfig;
import com.awd.dons.entity.Don;
import com.awd.dons.entity.Paiement;
import com.awd.dons.entity.Parrainage;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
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
        if (don.getDonateurEmail() != null) {
            data.put("donateurEmail", don.getDonateurEmail());
        }
        data.put("animalId", don.getAnimalId());
        data.put("montant", don.getMontant());
        data.put("numeroRecu", paiement.getRecu() != null ? paiement.getRecu().getNumero() : null);
        publier(RabbitMQConfig.CLE_DON_VALIDE, "DonValidé", data);
    }

    public void parrainageCree(Parrainage p) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("parrainageId", p.getId());
        data.put("donateurId", p.getDonateurId());
        if (p.getDonateurEmail() != null) {
            data.put("donateurEmail", p.getDonateurEmail());
        }
        data.put("animalId", p.getAnimalId());
        data.put("montantMensuel", p.getMontantMensuel());
        publier(RabbitMQConfig.CLE_PARRAINAGE_CREE, "ParrainageCréé", data);
    }

    public void parrainageTermine(Parrainage p, String motif) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("parrainageId", p.getId());
        data.put("donateurId", p.getDonateurId());
        if (p.getDonateurEmail() != null) {
            data.put("donateurEmail", p.getDonateurEmail());
        }
        data.put("animalId", p.getAnimalId());
        data.put("motif", motif != null ? motif : "");
        publier(RabbitMQConfig.CLE_PARRAINAGE_TERMINE, "ParrainageTerminé", data);
    }

    private void publier(String cle, String type, Map<String, Object> data) {
        try {
            EventEnvelope enveloppe = new EventEnvelope(
                    UUID.randomUUID().toString(),
                    type,
                    Instant.now().toString(),
                    data);
            String json = objectMapper.writeValueAsString(enveloppe);
            MessageProperties proprietes = new MessageProperties();
            proprietes.setContentType(MessageProperties.CONTENT_TYPE_JSON);
            proprietes.setContentEncoding(StandardCharsets.UTF_8.name());
            Message message = new Message(json.getBytes(StandardCharsets.UTF_8), proprietes);
            rabbitTemplate.send(RabbitMQConfig.EXCHANGE, cle, message);
            log.info("Événement publié [{}] : {}", cle, json);
        } catch (Exception ex) {
            log.error("Échec de publication [{}] : {}", cle, ex.getMessage());
        }
    }
}