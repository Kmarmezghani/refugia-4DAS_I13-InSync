package com.awd.ms3_familles.common.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public TopicExchange refugeExchange() {
        return new TopicExchange("refuge.events");
    }

    @Bean
    public MessageConverter jsonConverter() { // send JSON, not plain text
        return new Jackson2JsonMessageConverter();
    }
}