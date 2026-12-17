package com.awd.animaux.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Mode "log" : écrit l'événement dans les logs (tests, ou RabbitMQ non disponible). */
@Component
@ConditionalOnProperty(name = "refugia.events.mode", havingValue = "log")
public class LoggingEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingEventPublisher.class);

    @Override
    public void publier(EvenementMetier evenement) {
        log.info("[événement] {} ({}) : {}", evenement.envelope().eventType(), evenement.routingKey(),
                evenement.envelope());
    }
}