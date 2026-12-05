package com.awd.veterinaire.common.config;

import com.awd.veterinaire.service.VerificationAnimal;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;

@Configuration
public class VerificationAnimalConfig {

    @Bean
    @Profile("dev")
    VerificationAnimal verificationAnimalDev(@Value("${ms4.dev.animal-ids:1,2,12}") Set<Long> animauxConnus) {
        return animalId -> {
            if (!animauxConnus.contains(animalId)) {
                throw animalIntrouvable(animalId);
            }
        };
    }

    @Bean
    @Profile("!dev")
    VerificationAnimal verificationAnimalMs1(RestClient.Builder clientBuilder,
                                             @Value("${ms4.ms1.base-url}") String ms1BaseUrl) {
        RestClient client = clientBuilder.baseUrl(ms1BaseUrl).build();
        return animalId -> {
            try {
                client.get()
                        .uri("/api/animaux/{id}", animalId)
                        .retrieve()
                        .onStatus(status -> !status.is2xxSuccessful(), (request, response) -> {
                            if (response.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
                                throw animalIntrouvable(animalId);
                            }
                            throw new RestClientException("MS1 a renvoyé HTTP " + response.getStatusCode().value());
                        })
                        .toBodilessEntity();
            } catch (RestClientException exception) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "La vérification des animaux auprès de MS1 est indisponible.", exception);
            }
        };
    }

    private ResponseStatusException animalIntrouvable(Long animalId) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal introuvable : " + animalId);
    }
}