package com.awd.visites.client;

import feign.FeignException;
import feign.Request;
import feign.RetryableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnimalGatewayTest {

    private static final AnimalDto REX = new AnimalDto(1L, "Rex", "CHIEN", "DISPONIBLE");

    private AnimalClient client;
    private AnimalGateway gateway;

    @BeforeEach
    void preparer() {
        client = mock(AnimalClient.class);
        gateway = new AnimalGateway(client);   // chaque test a son propre circuit breaker
    }

    private static Request requete() {
        return Request.create(Request.HttpMethod.GET, "http://ms1-animaux/api/animaux/1",
                Map.of(), null, StandardCharsets.UTF_8, null);
    }

    private static RetryableException panneReseau() {
        return new RetryableException(-1, "MS1 injoignable", Request.HttpMethod.GET,
                new IOException("Connection refused"), (Long) null, requete());
    }

    @Test
    void reussitAuPremierEssai() {
        when(client.getAnimal(1L)).thenReturn(REX);

        assertEquals(REX, gateway.getAnimal(1L));
        verify(client, times(1)).getAnimal(1L);
    }

    @Test
    void reessaieApresUneErreurReseau() {
        when(client.getAnimal(1L)).thenThrow(panneReseau()).thenReturn(REX);

        assertEquals(REX, gateway.getAnimal(1L));
        verify(client, times(2)).getAnimal(1L);
    }

    @Test
    void abandonneApresTroisEssais() {
        when(client.getAnimal(1L)).thenThrow(panneReseau());

        assertThrows(RetryableException.class, () -> gateway.getAnimal(1L));
        verify(client, times(3)).getAnimal(1L);
    }

    @Test
    void animalInconnu_n_estPasReessaye() {
        when(client.getAnimal(9L)).thenThrow(
                new FeignException.NotFound("introuvable", requete(), null, Map.of()));

        assertThrows(FeignException.NotFound.class, () -> gateway.getAnimal(9L));
        verify(client, times(1)).getAnimal(9L);
    }

    @Test
    void circuitOuvert_apresLesEchecs_repondSansAppelerMS1() {
        when(client.getAnimal(1L)).thenThrow(panneReseau());

        // 1er appel : 3 essais, 3 echecs -> le circuit s'ouvre
        assertThrows(RetryableException.class, () -> gateway.getAnimal(1L));
        // 2e appel : refuse tout de suite, MS1 n'est plus appele
        assertThrows(CallNotPermittedException.class, () -> gateway.getAnimal(1L));

        verify(client, times(3)).getAnimal(1L);
    }
}
