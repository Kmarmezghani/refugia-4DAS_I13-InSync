package com.awd.visites.service;

import com.awd.visites.client.AnimalGateway;
import com.awd.visites.client.AnimalDto;
import com.awd.visites.common.exception.ConflictException;
import com.awd.visites.common.exception.ResourceNotFoundException;
import com.awd.visites.dto.VisiteRequest;
import com.awd.visites.dto.VisiteResponse;
import com.awd.visites.entity.Creneau;
import com.awd.visites.entity.StatutVisite;
import com.awd.visites.entity.Visite;
import com.awd.visites.event.EventPublisher;
import com.awd.visites.mapper.VisiteMapper;
import com.awd.visites.repository.CreneauRepository;
import com.awd.visites.repository.VisiteRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VisiteServiceTest {

    @Mock private VisiteRepository visiteRepository;
    @Mock private CreneauRepository creneauRepository;
    @Mock private AnimalGateway animalGateway;
    @Mock private EventPublisher eventPublisher;

    private VisiteService service;

    @BeforeEach
    void preparer() {
        service = new VisiteService(visiteRepository, creneauRepository, new VisiteMapper(),
                animalGateway, eventPublisher);
    }

    // ---------- outils ----------

    private Creneau creneau(LocalDateTime debut, int capacite, int placesRestantes) {
        return Creneau.builder()
                .id(1L)
                .date(debut.toLocalDate())
                .heureDebut(debut.toLocalTime())
                .heureFin(debut.toLocalTime().plusMinutes(30))
                .capacite(capacite)
                .placesRestantes(placesRestantes)
                .build();
    }

    private Visite visiteConfirmee() {
        return Visite.builder()
                .id(10L)
                .visiteurId("user-1")
                .animalId(1L)
                .creneauId(1L)
                .statut(StatutVisite.CONFIRMEE)
                .build();
    }

    private VisiteRequest requete() {
        return new VisiteRequest(1L, 1L);
    }

    // ---------- creer ----------

    @Test
    void creer_ok_reservePlace_copieLesDonneesDeMS1_etPublieUnEvenement() {
        Creneau c = creneau(LocalDateTime.now().plusDays(3), 2, 2);
        when(creneauRepository.findById(1L)).thenReturn(Optional.of(c));
        when(animalGateway.getAnimal(1L)).thenReturn(new AnimalDto(1L, "Rex", "CHIEN", "DISPONIBLE"));
        when(visiteRepository.save(any(Visite.class))).thenAnswer(inv -> {
            Visite v = inv.getArgument(0);
            v.setId(5L);
            return v;
        });

        VisiteResponse reponse = service.creer("user-1", requete());

        assertEquals(StatutVisite.CONFIRMEE, reponse.statut());
        assertEquals("Rex", reponse.nomAnimal());
        assertEquals("CHIEN", reponse.espece());
        assertEquals("user-1", reponse.visiteurId());
        assertEquals(1, c.getPlacesRestantes());
        verify(creneauRepository).flush();   // conflit de version detecte avant la publication
        verify(eventPublisher).publier(eq("visite.creee"), eq("VisiteCréée"), any());
    }

    @Test
    void creer_creneauIntrouvable_lance404() {
        when(creneauRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.creer("user-1", requete()));
        verifyNoInteractions(animalGateway, eventPublisher);
    }

    @Test
    void creer_creneauComplet_lance409_sansAppelerMS1() {
        Creneau c = creneau(LocalDateTime.now().plusDays(3), 2, 0);
        when(creneauRepository.findById(1L)).thenReturn(Optional.of(c));

        assertThrows(ConflictException.class, () -> service.creer("user-1", requete()));
        verifyNoInteractions(animalGateway, eventPublisher);
        verify(visiteRepository, never()).save(any());
    }

    @Test
    void creer_animalNonDisponible_lance409_etNeReservePasDePlace() {
        Creneau c = creneau(LocalDateTime.now().plusDays(3), 2, 2);
        when(creneauRepository.findById(1L)).thenReturn(Optional.of(c));
        when(animalGateway.getAnimal(1L)).thenReturn(new AnimalDto(1L, "Rex", "CHIEN", "ADOPTE"));

        assertThrows(ConflictException.class, () -> service.creer("user-1", requete()));
        assertEquals(2, c.getPlacesRestantes());
        verify(visiteRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    // ---------- annuler (regle des 24 h) ----------

    @Test
    void annuler_clientMoinsDe24h_lance409() {
        Visite v = visiteConfirmee();
        when(visiteRepository.findById(10L)).thenReturn(Optional.of(v));
        when(creneauRepository.findById(1L))
                .thenReturn(Optional.of(creneau(LocalDateTime.now().plusHours(5), 2, 1)));

        assertThrows(ConflictException.class, () -> service.annuler(10L, "test", false));
        assertEquals(StatutVisite.CONFIRMEE, v.getStatut());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void annuler_clientPlusDe24h_annuleLaVisite_libereLaPlace_etPublie() {
        Visite v = visiteConfirmee();
        Creneau c = creneau(LocalDateTime.now().plusDays(3), 2, 1);
        when(visiteRepository.findById(10L)).thenReturn(Optional.of(v));
        when(creneauRepository.findById(1L)).thenReturn(Optional.of(c));

        service.annuler(10L, "empeche", false);

        assertEquals(StatutVisite.ANNULEE, v.getStatut());
        assertEquals("empeche", v.getMotifAnnulation());
        assertEquals(2, c.getPlacesRestantes());
        verify(eventPublisher).publier(eq("visite.annulee"), eq("VisiteAnnulée"), any());
    }

    @Test
    void annuler_personnelMoinsDe24h_estAutorise() {
        Visite v = visiteConfirmee();
        Creneau c = creneau(LocalDateTime.now().plusHours(5), 2, 1);
        when(visiteRepository.findById(10L)).thenReturn(Optional.of(v));
        when(creneauRepository.findById(1L)).thenReturn(Optional.of(c));

        service.annuler(10L, null, true);

        assertEquals(StatutVisite.ANNULEE, v.getStatut());
        assertEquals(2, c.getPlacesRestantes());
    }

    @Test
    void annuler_visiteDejaAnnulee_lance409() {
        Visite v = visiteConfirmee();
        v.setStatut(StatutVisite.ANNULEE);
        when(visiteRepository.findById(10L)).thenReturn(Optional.of(v));

        assertThrows(ConflictException.class, () -> service.annuler(10L, null, true));
    }

    @Test
    void annuler_visiteIntrouvable_lance404() {
        when(visiteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.annuler(99L, null, true));
    }

    // ---------- marquerEffectuee ----------

    @Test
    void marquerEffectuee_ok() {
        Visite v = visiteConfirmee();
        when(visiteRepository.findById(10L)).thenReturn(Optional.of(v));
        when(visiteRepository.save(any(Visite.class))).thenAnswer(inv -> inv.getArgument(0));

        VisiteResponse reponse = service.marquerEffectuee(10L);

        assertEquals(StatutVisite.EFFECTUEE, reponse.statut());
    }

    @Test
    void marquerEffectuee_visiteAnnulee_lance409() {
        Visite v = visiteConfirmee();
        v.setStatut(StatutVisite.ANNULEE);
        when(visiteRepository.findById(10L)).thenReturn(Optional.of(v));

        assertThrows(ConflictException.class, () -> service.marquerEffectuee(10L));
    }

    // ---------- reaction a l'evenement StatutAnimalModifie (listener) ----------

    @Test
    void annulerVisitesAVenir_annuleLesVisitesFutures_etIgnoreLesVisitesPassees() {
        Visite future = visiteConfirmee();
        Visite passee = visiteConfirmee();
        passee.setId(11L);
        passee.setCreneauId(2L);

        Creneau creneauFutur = creneau(LocalDateTime.now().plusDays(3), 2, 1);
        Creneau creneauPasse = creneau(LocalDateTime.now().minusDays(3), 2, 1);
        creneauPasse.setId(2L);

        when(visiteRepository.findByAnimalIdAndStatut(1L, StatutVisite.CONFIRMEE))
                .thenReturn(List.of(future, passee));
        when(creneauRepository.findById(1L)).thenReturn(Optional.of(creneauFutur));
        when(creneauRepository.findById(2L)).thenReturn(Optional.of(creneauPasse));

        service.annulerVisitesAVenir(1L, "Animal plus disponible (ADOPTE)");

        assertEquals(StatutVisite.ANNULEE, future.getStatut());
        assertEquals("Animal plus disponible (ADOPTE)", future.getMotifAnnulation());
        assertEquals(2, creneauFutur.getPlacesRestantes());
        assertEquals(StatutVisite.CONFIRMEE, passee.getStatut());
        verify(eventPublisher, times(1)).publier(eq("visite.annulee"), eq("VisiteAnnulée"), any());
    }
}
