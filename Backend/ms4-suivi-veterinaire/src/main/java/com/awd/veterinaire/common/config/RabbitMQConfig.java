package com.awd.veterinaire.common.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {
    @Bean
    TopicExchange refugeEvents() {
        return new TopicExchange("refuge.events", true, false);
    }
}
