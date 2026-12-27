package com.awd.dons.common.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "refuge.events";

    public static final String CLE_DON_VALIDE = "don.valide";
    public static final String CLE_PARRAINAGE_CREE = "parrainage.cree";
    public static final String CLE_PARRAINAGE_TERMINE = "parrainage.termine";
    public static final String CLE_ADOPTION_FINALISEE = "adoption.finalisee";

    public static final String QUEUE_ADOPTION_FINALISEE = "dons.adoption.finalisee";

    @Bean
    public TopicExchange refugeExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    public Queue adoptionFinaliseeQueue() {
        return new Queue(QUEUE_ADOPTION_FINALISEE, true);
    }

    @Bean
    public Binding adoptionFinaliseeBinding(Queue adoptionFinaliseeQueue, TopicExchange refugeExchange) {
        return BindingBuilder.bind(adoptionFinaliseeQueue).to(refugeExchange).with(CLE_ADOPTION_FINALISEE);
    }
}