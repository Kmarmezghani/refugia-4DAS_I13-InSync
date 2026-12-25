package com.awd.veterinaire.common.config;

import com.awd.veterinaire.client.AnimalClient;
import com.awd.veterinaire.service.VerificationAnimal;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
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
    VerificationAnimal verificationAnimalMs1(AnimalClient client, CircuitBreaker circuitMs1) {
        return animalId -> {
            try {
                circuitMs1.executeRunnable(() -> {
                    AnimalClient.Animal animal = client.lire(animalId);
                    if (animal == null || !animalId.equals(animal.id())) {
                        throw new IllegalStateException("Réponse MS1 incohérente");
                    }
                });
            } catch (FeignException.NotFound exception) {
                throw animalIntrouvable(animalId);
            } catch (FeignException | CallNotPermittedException | IllegalStateException exception) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "La vérification des animaux auprès de MS1 est indisponible.", exception);
            }
        };
    }

    @Bean
    OkHttpClient clientHttp() {
        return new OkHttpClient.Builder()
                .callTimeout(Duration.ofSeconds(2))
                .followRedirects(false)
                .followSslRedirects(false)
                .retryOnConnectionFailure(false)
                .build();
    }

    @Bean
    CircuitBreaker circuitMs1() {
        return CircuitBreaker.of("ms1-animaux", CircuitBreakerConfig.custom()
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(15))
                .ignoreExceptions(FeignException.NotFound.class)
                .build());
    }

    private ResponseStatusException animalIntrouvable(Long animalId) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Animal introuvable : " + animalId);
    }
}
