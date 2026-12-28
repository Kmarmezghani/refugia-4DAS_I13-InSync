package com.awd.visites.entity;

import com.awd.visites.common.exception.ErrorResponse;
import com.awd.visites.common.exception.GlobalExceptionHandler;
import com.awd.visites.repository.CreneauRepository;
import com.awd.visites.repository.EvenementRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import com.awd.visites.client.AnimalClient;
import com.awd.visites.event.EventPublisher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Deux demandes lisent la meme derniere place : la premiere qui enregistre gagne,
 * la seconde est refusee (verrou optimiste), au lieu de reserver deux fois la meme place.
 */
// Memes doublures que VisiteApiIntegrationTest : Spring reutilise le meme contexte de test.
@SpringBootTest(classes = com.awd.visites.Ms6VisitesRendezvousApplication.class)
@AutoConfigureMockMvc
class ConcurrencePlacesTest {

    @Autowired private CreneauRepository creneauRepository;
    @Autowired private EvenementRepository evenementRepository;

    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private AnimalClient animalClient;
    @MockitoBean private EventPublisher eventPublisher;

    @AfterEach
    void nettoyer() {
        creneauRepository.deleteAll();
        evenementRepository.deleteAll();
    }

    @Test
    void dernierePlaceDuCreneau_laSecondeReservationEchoue() {
        Creneau cree = creneauRepository.save(Creneau.builder()
                .date(LocalDate.now().plusDays(5))
                .heureDebut(LocalTime.of(10, 0))
                .heureFin(LocalTime.of(10, 30))
                .capacite(1)
                .placesRestantes(1)
                .build());

        // deux demandes lisent le creneau avant que l'une d'elles n'enregistre
        Creneau demande1 = creneauRepository.findById(cree.getId()).orElseThrow();
        Creneau demande2 = creneauRepository.findById(cree.getId()).orElseThrow();

        demande1.reserverPlace();
        creneauRepository.saveAndFlush(demande1);

        demande2.reserverPlace();
        assertThrows(OptimisticLockingFailureException.class, () -> creneauRepository.saveAndFlush(demande2));

        assertEquals(0, creneauRepository.findById(cree.getId()).orElseThrow().getPlacesRestantes());
    }

    @Test
    void dernierePlaceDeLEvenement_laSecondeInscriptionEchoue() {
        Evenement cree = evenementRepository.save(Evenement.builder()
                .titre("Atelier")
                .type(TypeEvenement.ATELIER)
                .date(LocalDateTime.now().plusDays(7))
                .lieu("Refuge")
                .capacite(1)
                .placesRestantes(1)
                .statut(StatutEvenement.PLANIFIE)
                .build());

        Evenement demande1 = evenementRepository.findById(cree.getId()).orElseThrow();
        Evenement demande2 = evenementRepository.findById(cree.getId()).orElseThrow();

        demande1.setPlacesRestantes(0);
        evenementRepository.saveAndFlush(demande1);

        demande2.setPlacesRestantes(0);
        assertThrows(OptimisticLockingFailureException.class, () -> evenementRepository.saveAndFlush(demande2));
    }

    @Test
    void conflitDeVersion_estTraduitEnReponse409() {
        ResponseEntity<ErrorResponse> reponse = new GlobalExceptionHandler().handleConflitDeVersion(
                new OptimisticLockingFailureException("conflit"), new MockHttpServletRequest());

        assertEquals(HttpStatus.CONFLICT, reponse.getStatusCode());
    }
}
