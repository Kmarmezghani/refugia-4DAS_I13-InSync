package com.awd.dons.client;

import com.awd.dons.common.exception.ServiceIndisponibleException;
import com.awd.dons.dto.UtilisateurDTO;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/** Appel de ms8 protégé par Resilience4j (même principe que AnimalClientResilient). */
@Slf4j
@Primary
@Component
public class UtilisateurClientResilient implements UtilisateurClient {

    private final UtilisateurClient feign;

    public UtilisateurClientResilient(@Qualifier("utilisateurClientFeign") UtilisateurClient feign) {
        this.feign = feign;
    }

    @Override
    @CircuitBreaker(name = "ms8-utilisateurs")
    @Retry(name = "ms8-utilisateurs", fallbackMethod = "secours")
    public UtilisateurDTO findById(String id) {
        return feign.findById(id);
    }

    private UtilisateurDTO secours(String id, Throwable erreur) {
        if (erreur instanceof FeignException.FeignClientException reponseNormale) {
            throw reponseNormale;   // 404 : "Ce compte est introuvable" dans UtilisateurVerifier
        }
        log.warn("ms8 indisponible : {}", erreur.toString());
        throw new ServiceIndisponibleException("Le service des utilisateurs est indisponible, réessayez dans un instant");
    }
}