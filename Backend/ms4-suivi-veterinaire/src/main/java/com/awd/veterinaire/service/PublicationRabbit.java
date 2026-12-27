package com.awd.veterinaire.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@RequiredArgsConstructor
@Slf4j
public class PublicationRabbit {
    private final JdbcTemplate jdbc;
    private final RabbitTemplate rabbit;
    private final TopicExchange exchange;

    private record Envoi(long id, String type, String json) {}

    @Scheduled(cron = "${ms4.evenements.cron:*/5 * * * * *}")
    public void publier() {
        var envois = jdbc.query("select id, event_type, enveloppe from evenement_veterinaire order by id limit 50",
                (rs, i) -> new Envoi(rs.getLong(1), rs.getString(2), rs.getString(3)));
        for (Envoi envoi : envois) {
            if ("vaccination.rappel".equals(envoi.type()) && jdbc.queryForList(
                    "select id from evenement_veterinaire where id = ?", Long.class, envoi.id()).isEmpty()) {
                continue;
            }
            Message message = MessageBuilder.withBody(envoi.json().getBytes(StandardCharsets.UTF_8))
                    .setContentType(MessageProperties.CONTENT_TYPE_JSON).build();
            CorrelationData suivi = new CorrelationData();
            try {
                rabbit.send(exchange.getName(), envoi.type(), message, suivi);
                // Un envoi sans file destinataire peut être confirmé mais retourné par RabbitMQ.
                if (suivi.getFuture().get(5, TimeUnit.SECONDS).isAck() && suivi.getReturned() == null) {
                    jdbc.update("delete from evenement_veterinaire where id = ?", envoi.id());
                } else {
                    log.warn("Événement {} non livré, nouvel essai au prochain passage", envoi.id());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (AmqpException | ExecutionException | TimeoutException e) {
                log.warn("Envoi {} en attente ({})", envoi.id(), e.getClass().getSimpleName());
                return;
            }
        }
    }
}
