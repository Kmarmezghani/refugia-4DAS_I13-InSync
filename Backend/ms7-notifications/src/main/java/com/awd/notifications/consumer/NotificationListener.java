package com.awd.notifications.consumer;

import com.awd.notifications.dto.EventEnvelope;
import com.awd.notifications.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationListener {

    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;

    @RabbitListener(queues = "#{T(com.awd.notifications.common.config.RabbitMQConfig).queueNames()}")
    public void recevoir(String message,
                         @Header(AmqpHeaders.RECEIVED_ROUTING_KEY) String cle) {
        log.info("Événement reçu [{}] : {}", cle, message);
        try {
            EventEnvelope enveloppe = objectMapper.readValue(message, EventEnvelope.class);
            notificationService.traiter(cle, enveloppe);
        } catch (Exception ex) {
            // Message illisible : on l'ignore pour éviter une boucle infinie de relivraison
            log.error("Message ignoré [{}] : {}", cle, ex.getMessage());
        }
    }
}