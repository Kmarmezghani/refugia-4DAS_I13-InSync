package com.awd.ms3_familles.messaging;

import com.awd.ms3_familles.common.config.RabbitMQConfig;
import com.awd.ms3_familles.enums.IssuePlacement;
import com.awd.ms3_familles.enums.StatutPlacement;
import com.awd.ms3_familles.repository.PlacementRepository;
import com.awd.ms3_familles.service.PlacementService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;


@Component
    public class AdoptionEventListener {

        private final PlacementRepository repository;
        private final PlacementService service;

        public AdoptionEventListener(PlacementRepository repository, PlacementService service) {
            this.repository = repository;
            this.service = service;
        }

        @RabbitListener(queues = RabbitMQConfig.ADOPTION_QUEUE)
        @Transactional // lets us read the family's email
        public void onAdoptionFinalisee(Map<String, Object> event) {
            Map<?, ?> data = (Map<?, ?>) event.get("data");
            Long animalId = ((Number) data.get("animalId")).longValue();

            // no active placement (or message received twice) = nothing to do
            repository.findByAnimalIdAndStatut(animalId, StatutPlacement.EN_COURS)
                    .ifPresent(p -> service.terminerPlacement(p.getId(), IssuePlacement.ADOPTION));
        }
    }

