package com.awd.dons.client;

import com.awd.dons.common.exception.ServiceIndisponibleException;
import com.awd.dons.dto.AnimalDTO;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Appel de MS1 protégé par Resilience4j.
 * Les services injectent AnimalClient : ils reçoivent cette classe (@Primary),
 * qui délègue au vrai client Feign.
 */
@Slf4j
@Primary
@Component
public class AnimalClientResilient implements AnimalClient {

    private final AnimalClient feign;

    public AnimalClientResilient(@Qualifier("animalClientFeign") AnimalClient feign) {
        this.feign = feign;
    }

    @Override
    @CircuitBreaker(name = "ms1-animaux")
    @Retry(name = "ms1-animaux", fallbackMethod = "secours")
    public AnimalDTO findById(Long id) {
        return feign.findById(id);
    }

    /** Appelé quand l'appel échoue après les essais, ou quand le circuit est ouvert. */
    private AnimalDTO secours(Long id, Throwable erreur) {
        if (erreur instanceof FeignException.FeignClientException reponseNormale) {
            throw reponseNormale;   // 404, 403… : on laisse le service traiter (ex. "Cet animal est introuvable")
        }
        log.warn("MS1 indisponible : {}", erreur.toString());
        throw new ServiceIndisponibleException("Le service des animaux est indisponible, réessayez dans un instant");
    }
}