package com.awd.dons.service;

import com.awd.dons.client.AnimalClient;
import com.awd.dons.common.exception.ConflictException;
import com.awd.dons.common.exception.ResourceNotFoundException;
import com.awd.dons.dto.*;
import com.awd.dons.entity.*;
import com.awd.dons.event.EventPublisher;
import com.awd.dons.repository.DonRepository;
import com.awd.dons.repository.PaiementRepository;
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
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DonServiceTest {

    private static final String DONATEUR = "kc-amine";
    private static final String EMAIL = "amine@refugia.tn";
    private static final Long ANIMAL = 1L;

    @Mock
    DonRepository donRepository;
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
    DonService service;

    @BeforeEach
    void preparer() {
        when(donRepository.save(any(Don.class))).thenAnswer(i -> {
            Don d = i.getArgument(0);
            if (d.getId() == null) {
                d.setId("d1");
            }
            return d;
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
        AnimalDTO animal = mock(AnimalDTO.class);
        when(animalClient.findById(ANIMAL)).thenReturn(animal);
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

    private static Don don(StatutDon statut) {
        Don d = new Don();
        d.setId("d1");
        d.setDonateurId(DONATEUR);
        d.setDonateurEmail(EMAIL);
        d.setAnimalId(ANIMAL);
        d.setMontant(new BigDecimal("50"));
        d.setDateDon(LocalDateTime.now());
        d.setStatut(statut);
        return d;
    }

    private static PaiementDonRequest paiementCarte() {
        PaiementDonRequest req = mock(PaiementDonRequest.class);
        when(req.modePaiement()).thenReturn(ModePaiement.CARTE);
        return req;
    }

    @Test
    void creerUnDonPourUnAnimalLEnregistreEnAttente() {
        DonResponse reponse = service.creer(new DonRequest(DONATEUR, ANIMAL, new BigDecimal("50"), "Pour les soins"));

        assertThat(reponse).isNotNull();
        ArgumentCaptor<Don> captor = ArgumentCaptor.forClass(Don.class);
        verify(donRepository).save(captor.capture());
        Don enregistre = captor.getValue();
        assertThat(enregistre.getDonateurId()).isEqualTo(DONATEUR);
        assertThat(enregistre.getDonateurEmail()).isEqualTo(EMAIL);
        assertThat(enregistre.getAnimalId()).isEqualTo(ANIMAL);
        assertThat(enregistre.getMontant()).isEqualByComparingTo("50");
        assertThat(enregistre.getStatut()).isEqualTo(StatutDon.EN_ATTENTE);
        assertThat(enregistre.getDateDon()).isNotNull();
        verify(utilisateurVerifier).verifierDonateur(DONATEUR);
        verify(animalClient).findById(ANIMAL);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void unDonGeneralNAppellePasMs1() {
        service.creer(new DonRequest(DONATEUR, null, new BigDecimal("30"), "Pour le refuge"));

        verifyNoInteractions(animalClient);
        verify(donRepository).save(any(Don.class));
    }

    @Test
    void unDonPourUnAnimalInconnuDonne404() {
        when(animalClient.findById(99L)).thenThrow(FeignException.NotFound.class);

        assertThatThrownBy(() -> service.creer(new DonRequest(DONATEUR, 99L, new BigDecimal("50"), null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(donRepository, never()).save(any());
    }

    @Test
    void unDonateurInconnuBloqueLeDon() {
        doThrow(new ResourceNotFoundException("Donateur introuvable"))
                .when(utilisateurVerifier).verifierDonateur("inconnu");

        assertThatThrownBy(() -> service.creer(new DonRequest("inconnu", ANIMAL, new BigDecimal("50"), null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(animalClient);
        verify(donRepository, never()).save(any());
    }

    @Test
    void payerUnDonEnAttenteLeValideEtPublieDonValide() {
        Don d = don(StatutDon.EN_ATTENTE);
        when(donRepository.findById("d1")).thenReturn(Optional.of(d));

        PaiementResponse reponse = service.payerDon("d1", paiementCarte());

        assertThat(reponse).isNotNull();
        assertThat(d.getStatut()).isEqualTo(StatutDon.VALIDE);
        ArgumentCaptor<Paiement> captor = ArgumentCaptor.forClass(Paiement.class);
        verify(paiementService).enregistrerAvecRecu(captor.capture());
        Paiement paiement = captor.getValue();
        assertThat(paiement.getDonId()).isEqualTo("d1");
        assertThat(paiement.getParrainageId()).isNull();
        assertThat(paiement.getMontant()).isEqualByComparingTo("50");
        assertThat(paiement.getModePaiement()).isEqualTo(ModePaiement.CARTE);
        assertThat(paiement.getStatut()).isEqualTo(StatutPaiement.VALIDE);
        assertThat(paiement.getRecu()).isNotNull();
        verify(eventPublisher).donValide(eq(d), any(Paiement.class));
    }

    @Test
    void payerUnDonDejaValideDonne409() {
        when(donRepository.findById("d1")).thenReturn(Optional.of(don(StatutDon.VALIDE)));

        assertThatThrownBy(() -> service.payerDon("d1", paiementCarte()))
                .isInstanceOf(ConflictException.class);
        verifyNoInteractions(paiementService);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void annulerUnDonEnAttenteLePasseEnAnnule() {
        Don d = don(StatutDon.EN_ATTENTE);
        when(donRepository.findById("d1")).thenReturn(Optional.of(d));

        service.annuler("d1");

        assertThat(d.getStatut()).isEqualTo(StatutDon.ANNULE);
        verify(donRepository).save(d);
    }

    @Test
    void annulerUnDonDejaValideDonne409() {
        when(donRepository.findById("d1")).thenReturn(Optional.of(don(StatutDon.VALIDE)));

        assertThatThrownBy(() -> service.annuler("d1"))
                .isInstanceOf(ConflictException.class);
        verify(donRepository, never()).save(any());
    }

    @Test
    void mesDonsRenvoieLesDonsDuDonateurConnecte() {
        when(donRepository.findByDonateurIdOrderByDateDonDesc(DONATEUR))
                .thenReturn(List.of(don(StatutDon.VALIDE), don(StatutDon.EN_ATTENTE)));

        List<DonResponse> dons = service.mesDons(DONATEUR);

        assertThat(dons).hasSize(2);
        verify(donRepository).findByDonateurIdOrderByDateDonDesc(DONATEUR);
    }

    @Test
    void unDonInconnuDonne404() {
        when(donRepository.findById("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById("x"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}