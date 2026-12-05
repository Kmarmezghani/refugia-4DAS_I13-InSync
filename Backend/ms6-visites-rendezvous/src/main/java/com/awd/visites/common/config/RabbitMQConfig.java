package com.awd.visites.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "refuge.events";
    public static final String QUEUE_STATUT_ANIMAL = "ms6.animal.statut";
    public static final String RK_STATUT_ANIMAL = "animal.statut.modifie";

    // Exchange commun de tout le projet (topic, durable)
    @Bean
    public TopicExchange refugeEvents() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    // Queue de MS6 : elle reçoit StatutAnimalModifié (publié par MS1)
    @Bean
    public Queue queueStatutAnimal() {
        return new Queue(QUEUE_STATUT_ANIMAL, true);
    }

    @Bean
    public Binding bindingStatutAnimal() {
        return BindingBuilder.bind(queueStatutAnimal()).to(refugeEvents()).with(RK_STATUT_ANIMAL);
    }

    // Les messages sont envoyés et reçus en JSON
    @Bean
    public MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        // On ignore l'en-tête __TypeId__ (classe de l'autre service) : le type vient du listener
        converter.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        return converter;
    }
}