package com.awd.visites.service;

import com.awd.visites.common.exception.ConflictException;
import com.awd.visites.dto.InscriptionRequest;
import com.awd.visites.dto.InscriptionResponse;
import com.awd.visites.entity.Evenement;
import com.awd.visites.entity.Inscription;
import com.awd.visites.entity.StatutEvenement;
import com.awd.visites.entity.StatutInscription;
import com.awd.visites.entity.TypeEvenement;
import com.awd.visites.event.EventPublisher;
import com.awd.visites.mapper.InscriptionMapper;
import com.awd.visites.repository.EvenementRepository;
import com.awd.visites.repository.InscriptionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InscriptionServiceTest {

    @Mock private InscriptionRepository inscriptionRepository;
    @Mock private EvenementRepository evenementRepository;
    @Mock private EventPublisher eventPublisher;

    private InscriptionService service;

    @BeforeEach
    void preparer() {
        service = new InscriptionService(inscriptionRepository, evenementRepository,
                new InscriptionMapper(), eventPublisher);
    }

    private Evenement evenement(int capacite, int placesRestantes, StatutEvenement statut) {
        return Evenement.builder()
                .id(1L)
                .titre("Journee d'adoption")
                .type(TypeEvenement.JOURNEE_ADOPTION)
                .date(LocalDateTime.now().plusDays(10))
                .lieu("Refuge")
                .capacite(capacite)
                .placesRestantes(placesRestantes)
                .statut(statut)
                .build();
    }

    private Inscription inscription(Long id, String participantId, StatutInscription statut) {
        return Inscription.builder()
                .id(id)
                .evenementId(1L)
                .participantId(participantId)
                .statut(statut)
                .dateInscription(LocalDateTime.now())
                .build();
    }

    // ---------- inscrire ----------

    @Test
    void inscrire_avecPlaceDisponible_statutInscrit_etDecompteLesPlaces() {
        Evenement e = evenement(2, 2, StatutEvenement.PLANIFIE);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(e));
        when(inscriptionRepository.save(any(Inscription.class))).thenAnswer(inv -> inv.getArgument(0));

        InscriptionResponse reponse = service.inscrire(1L, new InscriptionRequest("user-1"));

        assertEquals(StatutInscription.INSCRIT, reponse.statut());
        assertEquals(1, e.getPlacesRestantes());
    }

    @Test
    void inscrire_evenementComplet_statutEnAttente_etPlacesInchangees() {
        Evenement e = evenement(1, 0, StatutEvenement.PLANIFIE);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(e));
        when(inscriptionRepository.save(any(Inscription.class))).thenAnswer(inv -> inv.getArgument(0));

        InscriptionResponse reponse = service.inscrire(1L, new InscriptionRequest("user-2"));

        assertEquals(StatutInscription.EN_ATTENTE, reponse.statut());
        assertEquals(0, e.getPlacesRestantes());
    }

    @Test
    void inscrire_participantDejaInscrit_lance409() {
        Evenement e = evenement(2, 1, StatutEvenement.PLANIFIE);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(e));
        when(inscriptionRepository.existsByEvenementIdAndParticipantIdAndStatutIn(
                eq(1L), eq("user-1"), anyCollection())).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.inscrire(1L, new InscriptionRequest("user-1")));
        verify(inscriptionRepository, never()).save(any());
    }

    @Test
    void inscrire_evenementAnnule_lance409() {
        Evenement e = evenement(2, 2, StatutEvenement.ANNULE);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(e));

        assertThrows(ConflictException.class,
                () -> service.inscrire(1L, new InscriptionRequest("user-1")));
        verify(inscriptionRepository, never()).save(any());
    }

    // ---------- desinscrire (liste d'attente) ----------

    @Test
    void desinscrire_avecListeDAttente_promeutLePremier_etPublieUnEvenement() {
        Evenement e = evenement(1, 0, StatutEvenement.PLANIFIE);
        Inscription inscrit = inscription(10L, "user-1", StatutInscription.INSCRIT);
        Inscription enAttente = inscription(11L, "user-2", StatutInscription.EN_ATTENTE);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(e));
        when(inscriptionRepository.findById(10L)).thenReturn(Optional.of(inscrit));
        when(inscriptionRepository.findFirstByEvenementIdAndStatutOrderByDateInscriptionAsc(
                1L, StatutInscription.EN_ATTENTE)).thenReturn(Optional.of(enAttente));

        service.desinscrire(1L, 10L);

        assertEquals(StatutInscription.ANNULEE, inscrit.getStatut());
        assertEquals(StatutInscription.INSCRIT, enAttente.getStatut());
        assertEquals(0, e.getPlacesRestantes());
        verify(eventPublisher).publier(eq("liste-attente.promue"), eq("ListeAttentePromue"), any());
    }

    @Test
    void desinscrire_sansListeDAttente_libereLaPlace() {
        Evenement e = evenement(2, 1, StatutEvenement.PLANIFIE);
        Inscription inscrit = inscription(10L, "user-1", StatutInscription.INSCRIT);
        when(evenementRepository.findById(1L)).thenReturn(Optional.of(e));
        when(inscriptionRepository.findById(10L)).thenReturn(Optional.of(inscrit));
        when(inscriptionRepository.findFirstByEvenementIdAndStatutOrderByDateInscriptionAsc(
                1L, StatutInscription.EN_ATTENTE)).thenReturn(Optional.empty());

        service.desinscrire(1L, 10L);

        assertEquals(StatutInscription.ANNULEE, inscrit.getStatut());
        assertEquals(2, e.getPlacesRestantes());
        verifyNoInteractions(eventPublisher);
    }
}
