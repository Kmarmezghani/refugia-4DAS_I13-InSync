package com.awd.notifications.common.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "refuge.events";
    public static final String QUEUE_PREFIX = "notifications.";

    // Les 17 clés de routage du catalogue d'événements (section 6.2)
    public static final List<String> ROUTING_KEYS = List.of(
            "animal.cree",
            "animal.statut.modifie",
            "demande.creee",
            "demande.acceptee",
            "demande.refusee",
            "adoption.finalisee",
            "placement.cree",
            "placement.termine",
            "vaccination.rappel",
            "consultation.enregistree",
            "don.valide",
            "parrainage.cree",
            "parrainage.termine",
            "visite.creee",
            "visite.annulee",
            "evenement.annule",
            "liste-attente.promue");

    // Noms des queues, utilisés par le listener
    public static String[] queueNames() {
        return ROUTING_KEYS.stream().map(k -> QUEUE_PREFIX + k).toArray(String[]::new);
    }

    @Bean
    public TopicExchange refugeExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    // Crée les 17 queues durables et les relie à l'exchange par leur clé
    @Bean
    public Declarables queuesEtBindings(TopicExchange refugeExchange) {
        List<Declarable> elements = new ArrayList<>();
        for (String cle : ROUTING_KEYS) {
            Queue queue = new Queue(QUEUE_PREFIX + cle, true);
            Binding binding = BindingBuilder.bind(queue).to(refugeExchange).with(cle);
            elements.add(queue);
            elements.add(binding);
        }
        return new Declarables(elements);
    }
}