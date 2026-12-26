package com.awd.ms3_familles.service;

import com.awd.ms3_familles.Client.UtilisateurClient;
import com.awd.ms3_familles.common.exception.ConflictException;
import com.awd.ms3_familles.common.exception.ResourceNotFoundException;
import com.awd.ms3_familles.common.exception.ServiceIndisponibleException;
import com.awd.ms3_familles.dto.UtilisateurDto;
import feign.FeignException;
import org.springframework.cloud.client.circuitbreaker.NoFallbackAvailableException;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

@Component
public class UtilisateurVerificateur {
    private final UtilisateurClient client;

    public UtilisateurVerificateur(UtilisateurClient client) {
        this.client = client;
    }

    public UtilisateurDto chargerActif(Long id) {
        UtilisateurDto u;
        try {
            u = client.getById(id);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Utilisateur introuvable : " + id);
        } catch (NoFallbackAvailableException e) {
            Throwable cause = e.getCause();
            while (cause instanceof CompletionException || cause instanceof ExecutionException) {
                cause = cause.getCause();
            }
            if (cause instanceof FeignException.NotFound) {
                throw new ResourceNotFoundException("Utilisateur introuvable : " + id);
            }
            throw new ServiceIndisponibleException("MS8 indisponible");
        }
        if (!"ACTIF".equals(u.statut())) {
            throw new ConflictException("Ce compte utilisateur n'est pas actif");
        }
        return u;
    }
}