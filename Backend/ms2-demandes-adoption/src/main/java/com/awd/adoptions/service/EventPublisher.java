package com.awd.adoptions.service;

import com.awd.adoptions.common.config.RabbitConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();

    public void publier(String cle, String type, Map<String, Object> data) {
        try {
            Map<String, Object> enveloppe = new LinkedHashMap<>();
            enveloppe.put("eventId", UUID.randomUUID().toString());
            enveloppe.put("eventType", type);
            enveloppe.put("occurredAt", LocalDateTime.now().toString());
            enveloppe.put("data", data);

            Message message = MessageBuilder.withBody(mapper.writeValueAsBytes(enveloppe))
                    .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                    .build();
            rabbitTemplate.send(RabbitConfig.EXCHANGE, cle, message);
            log.info("Événement publié : {} ({})", type, cle);
        } catch (Exception e) {
            log.warn("Publication de {} impossible : {}", type, e.getMessage());
        }
    }
}