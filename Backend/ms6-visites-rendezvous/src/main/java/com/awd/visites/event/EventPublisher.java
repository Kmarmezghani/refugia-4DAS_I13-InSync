package com.awd.visites.event;

import com.awd.visites.common.config.RabbitMQConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publier(String routingKey, String eventType, Map<String, Object> data) {
        EventEnvelope envelope = EventEnvelope.of(eventType, data);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE, routingKey, envelope);
        log.info("Événement publié : {} ({}) -> {}", eventType, routingKey, data);
    }
}