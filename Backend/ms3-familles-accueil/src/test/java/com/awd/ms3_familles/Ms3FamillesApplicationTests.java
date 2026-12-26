package com.awd.ms3_familles;

import com.awd.ms3_familles.Client.AnimalClient;
import com.awd.ms3_familles.Client.UtilisateurClient;
import com.awd.ms3_familles.common.exception.ConflictException;
import com.awd.ms3_familles.dto.*;
import com.awd.ms3_familles.entity.*;
import com.awd.ms3_familles.enums.*;
import com.awd.ms3_familles.messaging.*;
import com.awd.ms3_familles.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@Transactional // each test is undone at the end
class Ms3FamillesApplicationTests {

    @Autowired FamilleService familles;
    @Autowired PlacementService placements;
    @Autowired AdoptionEventListener listener;
    @MockitoBean AnimalClient animalClient;           // fake MS1
    @MockitoBean UtilisateurClient utilisateurClient; // fake MS8
    @MockitoBean EventPublisher publisher;            // fake sending

    // creates a family with ONE place, and a fake available dog
    private PlacementRequest preparer(long animalId) {
        when(utilisateurClient.getById(1L)).thenReturn(new UtilisateurDto(
                1L, "kc-1", "Test", "Famille", "t@test.com", "20000000", null, "ACTIF"));
        FamilleAccueil f = familles.creerFamille(
                new FamilleRequest(1L, 1, new ArrayList<>(List.of("CHIEN"))));
        when(animalClient.getAnimalById(animalId))
                .thenReturn(Map.of("statut", "DISPONIBLE", "espece", "CHIEN"));
        return new PlacementRequest(animalId, f.getId(),
                LocalDate.now(), LocalDate.now().plusDays(10), "test");
    }

    @Test
    void familleePleineRefuse() {
        PlacementRequest premier = preparer(1);
        placements.creerPlacement(premier);
        PlacementRequest second = new PlacementRequest(2L, premier.familleId(),
                LocalDate.now(), LocalDate.now().plusDays(10), "test");
        assertThrows(ConflictException.class, () -> placements.creerPlacement(second));
    }

    @Test
    void adoptionTermineLePlacement() {
        Placement p = placements.creerPlacement(preparer(1));
        listener.onAdoptionFinalisee(Map.of("data", Map.of("animalId", 1)));
        assertEquals(StatutPlacement.TERMINE, p.getStatut());
        assertEquals(IssuePlacement.ADOPTION, p.getIssue());
    }
}