package com.awd.dons.service;

import com.awd.dons.client.AnimalClient;
import com.awd.dons.common.exception.ConflictException;
import com.awd.dons.common.exception.ResourceNotFoundException;
import com.awd.dons.dto.*;
import com.awd.dons.entity.*;
import com.awd.dons.event.EventPublisher;
import com.awd.dons.repository.PaiementRepository;
import com.awd.dons.repository.ParrainageRepository;
import feign.FeignException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ParrainageServiceTest {

    private static final String DONATEUR = "kc-amine";
    private static final String EMAIL = "amine@refugia.tn";
    private static final Long ANIMAL = 1L;

    @Mock
    ParrainageRepository parrainageRepository;
    @Mock
    PaiementRepository paiementRepository;
    @Mock
    PaiementService paiementService;
    @Mock
    AnimalClient animalClient;
    @Mock
    UtilisateurVerifier utilisateurVerifier;
    @Mock
    EventPublisher eventPublisher;
    @InjectMocks
    ParrainageService service;

    @BeforeEach
    void preparer() {
        when(parrainageRepository.save(any(Parrainage.class))).thenAnswer(i -> {
            Parrainage p = i.getArgument(0);
            if (p.getId() == null) {
                p.setId("p1");
            }
            return p;
        });
        when(paiementService.enregistrerAvecRecu(any(Paiement.class))).thenAnswer(i -> {
            Paiement pa = i.getArgument(0);
            pa.setId("pa1");
            Recu recu = new Recu();
            recu.setNumero("REC-2026-PA1");
            recu.setMontant(pa.getMontant());
            recu.setDateEmission(LocalDateTime.now());
            pa.setRecu(recu);
            return pa;
        });
        AnimalDTO animalDisponible = mock(AnimalDTO.class);
        when(animalClient.findById(ANIMAL)).thenReturn(animalDisponible);
        connecter(DONATEUR, EMAIL);
    }

    @AfterEach
    void nettoyer() {
        SecurityContextHolder.clearContext();
    }

    private static void connecter(String sub, String email) {
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject(sub)
                .claim("email", email)
                .build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt));
    }

    private static ParrainageRequest demande() {
        return new ParrainageRequest(DONATEUR, ANIMAL, new BigDecimal("50"));
    }

    private static Parrainage parrainage(StatutParrainage statut) {
        Parrainage p = new Parrainage();
        p.setId("p1");
        p.setDonateurId(DONATEUR);
        p.setDonateurEmail(EMAIL);
        p.setAnimalId(ANIMAL);
        p.setMontantMensuel(new BigDecimal("50"));
        p.setDateDebut(LocalDate.now().minusMonths(2));
        p.setStatut(statut);
        return p;
    }

    private static ChangementStatutRequest changement(StatutParrainage statut, String motif) {
        ChangementStatutRequest req = mock(ChangementStatutRequest.class);
        when(req.statut()).thenReturn(statut);
        when(req.motif()).thenReturn(motif);
        return req;
    }

    private static PaiementParrainageRequest paiementCarte() {
        PaiementParrainageRequest req = mock(PaiementParrainageRequest.class);
        when(req.modePaiement()).thenReturn(ModePaiement.CARTE);
        return req;
    }

    @Test
    void creerUnParrainageValideLEnregistreActifEtPublieLEvenement() {
        when(parrainageRepository.existsByDonateurIdAndAnimalIdAndStatutIn(eq(DONATEUR), eq(ANIMAL), any()))
                .thenReturn(false);

        ParrainageResponse reponse = service.creer(demande());

        assertThat(reponse).isNotNull();
        ArgumentCaptor<Parrainage> captor = ArgumentCaptor.forClass(Parrainage.class);
        verify(parrainageRepository).save(captor.capture());
        Parrainage enregistre = captor.getValue();
        assertThat(enregistre.getDonateurId()).isEqualTo(DONATEUR);
        assertThat(enregistre.getDonateurEmail()).isEqualTo(EMAIL);
        assertThat(enregistre.getAnimalId()).isEqualTo(ANIMAL);
        assertThat(enregistre.getMontantMensuel()).isEqualByComparingTo("50");
        assertThat(enregistre.getStatut()).isEqualTo(StatutParrainage.ACTIF);
        assertThat(enregistre.getDateDebut()).isEqualTo(LocalDate.now());
        verify(utilisateurVerifier).verifierDonateur(DONATEUR);
        verify(eventPublisher).parrainageCree(enregistre);
    }

    @Test
    void parrainerUnAnimalAdopteDonne409() {
        AnimalDTO animalAdopte = mock(AnimalDTO.class);
        when(animalAdopte.statut()).thenAnswer(i -> "ADOPTE");
        when(animalClient.findById(ANIMAL)).thenReturn(animalAdopte);

        assertThatThrownBy(() -> service.creer(demande()))
                .isInstanceOf(ConflictException.class);
        verify(parrainageRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void parrainerDeuxFoisLeMemeAnimalDonne409() {
        when(parrainageRepository.existsByDonateurIdAndAnimalIdAndStatutIn(eq(DONATEUR), eq(ANIMAL), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.creer(demande()))
                .isInstanceOf(ConflictException.class);
        verify(parrainageRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void parrainerUnAnimalInconnuDeMs1Donne404() {
        when(animalClient.findById(ANIMAL)).thenThrow(FeignException.NotFound.class);

        assertThatThrownBy(() -> service.creer(demande()))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(parrainageRepository, never()).save(any());
    }

    @Test
    void unDonateurInconnuBloqueLaCreationAvantDAppelerMs1() {
        doThrow(new ResourceNotFoundException("Donateur introuvable"))
                .when(utilisateurVerifier).verifierDonateur(DONATEUR);

        assertThatThrownBy(() -> service.creer(demande()))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(animalClient);
        verify(parrainageRepository, never()).save(any());
    }

    @Test
    void terminerAvecUnMotifFixeLaDateDeFinEtPublieLeMotif() {
        Parrainage p = parrainage(StatutParrainage.ACTIF);
        when(parrainageRepository.findById("p1")).thenReturn(Optional.of(p));

        service.changerStatut("p1", changement(StatutParrainage.TERMINE, "Demande du donateur"));

        assertThat(p.getStatut()).isEqualTo(StatutParrainage.TERMINE);
        assertThat(p.getDateFin()).isEqualTo(LocalDate.now());
        verify(eventPublisher).parrainageTermine(p, "Demande du donateur");
    }

    @Test
    void terminerSansMotifUtiliseLeMotifParDefaut() {
        Parrainage p = parrainage(StatutParrainage.ACTIF);
        when(parrainageRepository.findById("p1")).thenReturn(Optional.of(p));

        service.changerStatut("p1", changement(StatutParrainage.TERMINE, " "));

        verify(eventPublisher).parrainageTermine(p, "Parrainage terminé par le refuge");
    }

    @Test
    void suspendreUnParrainageNePubliePasDEvenementDeFin() {
        Parrainage p = parrainage(StatutParrainage.ACTIF);
        when(parrainageRepository.findById("p1")).thenReturn(Optional.of(p));

        service.changerStatut("p1", changement(StatutParrainage.SUSPENDU, null));

        assertThat(p.getStatut()).isEqualTo(StatutParrainage.SUSPENDU);
        assertThat(p.getDateFin()).isNull();
        verify(eventPublisher, never()).parrainageTermine(any(), any());
    }

    @Test
    void modifierUnParrainageDejaTermineDonne409() {
        when(parrainageRepository.findById("p1")).thenReturn(Optional.of(parrainage(StatutParrainage.TERMINE)));

        assertThatThrownBy(() -> service.changerStatut("p1", changement(StatutParrainage.ACTIF, null)))
                .isInstanceOf(ConflictException.class);
        verify(parrainageRepository, never()).save(any());
    }

    @Test
    void remettreLeMemeStatutDonne409() {
        when(parrainageRepository.findById("p1")).thenReturn(Optional.of(parrainage(StatutParrainage.ACTIF)));

        assertThatThrownBy(() -> service.changerStatut("p1", changement(StatutParrainage.ACTIF, null)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void mesParrainagesRenvoieLesParrainagesDuDonateurConnecte() {
        when(parrainageRepository.findByDonateurIdOrderByDateDebutDesc(DONATEUR))
                .thenReturn(List.of(parrainage(StatutParrainage.ACTIF), parrainage(StatutParrainage.TERMINE)));

        List<ParrainageResponse> parrainages = service.mesParrainages(DONATEUR);

        assertThat(parrainages).hasSize(2);
        verify(parrainageRepository).findByDonateurIdOrderByDateDebutDesc(DONATEUR);
    }

    @Test
    void unParrainageInconnuDonne404() {
        when(parrainageRepository.findById("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById("x"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void payerLeMoisCreeUnPaiementValideAvecUnRecu() {
        when(parrainageRepository.findById("p1")).thenReturn(Optional.of(parrainage(StatutParrainage.ACTIF)));
        when(paiementRepository.existsByParrainageIdAndStatutAndDatePaiementBetween(
                eq("p1"), eq(StatutPaiement.VALIDE), any(), any())).thenReturn(false);

        PaiementResponse reponse = service.payerMois("p1", paiementCarte());

        assertThat(reponse).isNotNull();
        ArgumentCaptor<Paiement> captor = ArgumentCaptor.forClass(Paiement.class);
        verify(paiementService).enregistrerAvecRecu(captor.capture());
        Paiement paiement = captor.getValue();
        assertThat(paiement.getParrainageId()).isEqualTo("p1");
        assertThat(paiement.getDonId()).isNull();
        assertThat(paiement.getMontant()).isEqualByComparingTo("50");
        assertThat(paiement.getModePaiement()).isEqualTo(ModePaiement.CARTE);
        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.VALIDE);
    }

    @Test
    void payerDeuxFoisLeMemeMoisDonne409() {
        when(parrainageRepository.findById("p1")).thenReturn(Optional.of(parrainage(StatutParrainage.ACTIF)));
        when(paiementRepository.existsByParrainageIdAndStatutAndDatePaiementBetween(
                eq("p1"), eq(StatutPaiement.VALIDE), any(), any())).thenReturn(true);

        assertThatThrownBy(() -> service.payerMois("p1", paiementCarte()))
                .isInstanceOf(ConflictException.class);
        verifyNoInteractions(paiementService);
    }

    @Test
    void payerUnParrainageSuspenduDonne409() {
        when(parrainageRepository.findById("p1")).thenReturn(Optional.of(parrainage(StatutParrainage.SUSPENDU)));

        assertThatThrownBy(() -> service.payerMois("p1", paiementCarte()))
                .isInstanceOf(ConflictException.class);
        verifyNoInteractions(paiementService);
    }

    @Test
    void lAdoptionTermineTousLesParrainagesEnCoursDeLAnimal() {
        Parrainage actif = parrainage(StatutParrainage.ACTIF);
        Parrainage suspendu = parrainage(StatutParrainage.SUSPENDU);
        suspendu.setId("p2");
        when(parrainageRepository.findByAnimalIdAndStatutIn(eq(ANIMAL), any())).thenReturn(List.of(actif, suspendu));
        when(parrainageRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        int termines = service.terminerPourAdoption(ANIMAL);

        assertThat(termines).isEqualTo(2);
        assertThat(actif.getStatut()).isEqualTo(StatutParrainage.TERMINE);
        assertThat(suspendu.getStatut()).isEqualTo(StatutParrainage.TERMINE);
        assertThat(actif.getDateFin()).isEqualTo(LocalDate.now());
        verify(eventPublisher, times(2)).parrainageTermine(any(), eq("L'animal a été adopté"));
    }
}