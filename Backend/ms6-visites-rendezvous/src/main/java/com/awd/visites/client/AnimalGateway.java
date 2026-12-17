package com.awd.visites.client;

import feign.FeignException;
import feign.RetryableException;
import feign.codec.DecodeException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Appel de MS1 protege par Resilience4j.
 *
 * Retry : 3 essais en tout (300 ms entre chaque), seulement pour les erreurs reseau
 * (MS1 injoignable ou trop lent).
 *
 * Circuit breaker : apres 3 appels dont la moitie echoue, le circuit s'ouvre 10 secondes :
 * MS6 repond tout de suite (503) sans appeler MS1. Un 404 (animal inconnu) ou une reponse
 * illisible ne comptent pas comme une panne de MS1.
 */
@Component
public class AnimalGateway {

    private final AnimalClient animalClient;
    private final CircuitBreaker circuitBreaker;
    private final Retry retry;

    public AnimalGateway(AnimalClient animalClient) {
        this.animalClient = animalClient;

        this.circuitBreaker = CircuitBreaker.of("ms1", CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(6)
                .minimumNumberOfCalls(3)
                .failureRateThreshold(50)
                .waitDurationInOpenState(Duration.ofSeconds(10))
                .permittedNumberOfCallsInHalfOpenState(1)
                .ignoreExceptions(FeignException.NotFound.class, DecodeException.class)
                .build());

        this.retry = Retry.of("ms1", RetryConfig.custom()
                .maxAttempts(3)
                .waitDuration(Duration.ofMillis(300))
                .retryExceptions(RetryableException.class)
                .build());
    }

    public AnimalDto getAnimal(Long id) {
        Supplier<AnimalDto> appel = () -> animalClient.getAnimal(id);
        Supplier<AnimalDto> protege = Retry.decorateSupplier(retry,
                CircuitBreaker.decorateSupplier(circuitBreaker, appel));
        return protege.get();
    }
}
