package com.awd.adoptions.common.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "refuge.events";

    @Bean
    public TopicExchange refugeEvents() {
        return new TopicExchange(EXCHANGE, true, false);   // durable, topic
    }
}