package com.awd.animaux.common.config;

import com.awd.animaux.event.Evenements;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MS1 est producteur : il déclare l'exchange refuge.events (même déclaration que MS6 et MS7)
 * et envoie ses événements en JSON (content-type application/json), convention de l'équipe.
 */
@Configuration
public class RabbitMQConfig {

    @Bean
    public TopicExchange refugeEventsExchange() {
        return new TopicExchange(Evenements.EXCHANGE, true, false);
    }

    /** ObjectMapper de Spring : occurredAt (Instant) est écrit au format ISO, lisible en String par MS7. */
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}