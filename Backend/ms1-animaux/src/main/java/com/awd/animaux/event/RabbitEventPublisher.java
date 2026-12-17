package com.awd.animaux.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Publie l'enveloppe en JSON sur l'exchange refuge.events avec sa clé de routage.
 * Content-type "text/json" : lisible par les deux types de consommateurs de l'équipe,
 * MS6 (Jackson, attend "json") et MS7 (lit un String, attend "text").
 */
@Component
@ConditionalOnProperty(name = "refugia.events.mode", havingValue = "rabbit", matchIfMissing = true)
public class RabbitEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(RabbitEventPublisher.class);
    static final String CONTENT_TYPE = "text/json";

    private final RabbitTemplate rabbitTemplate;

    public RabbitEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Override
    public void publier(EvenementMetier evenement) {
        String type = evenement.envelope().eventType();
        try {
            rabbitTemplate.convertAndSend(Evenements.EXCHANGE, evenement.routingKey(), evenement.envelope(),
                    message -> {
                        message.getMessageProperties().setContentType(CONTENT_TYPE);
                        return message;
                    });
            log.info("[RabbitMQ] {} envoyé ({})", type, evenement.routingKey());
        } catch (AmqpException e) {
            // La modification est déjà enregistrée (après commit) : on ne renvoie pas d'erreur au client.
            log.error("[RabbitMQ] échec d'envoi de {} : {}", type, e.getMessage());
        }
    }
}