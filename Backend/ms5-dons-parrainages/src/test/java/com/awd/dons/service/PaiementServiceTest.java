package com.awd.dons.service;


import com.awd.dons.common.exception.ResourceNotFoundException;
import com.awd.dons.dto.RecuResponse;
import com.awd.dons.entity.*;
import com.awd.dons.repository.DonRepository;
import com.awd.dons.repository.PaiementRepository;
import com.awd.dons.repository.ParrainageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PaiementServiceTest {

    @Mock
    PaiementRepository paiementRepository;
    @Mock
    DonRepository donRepository;
    @Mock
    ParrainageRepository parrainageRepository;
    @InjectMocks
    PaiementService service;

    @BeforeEach
    void preparer() {
        when(paiementRepository.save(any(Paiement.class))).thenAnswer(i -> {
            Paiement pa = i.getArgument(0);
            if (pa.getId() == null) {
                pa.setId("6b2e8fe8abc");
            }
            return pa;
        });
    }

    private static Paiement paiement(String donId, String parrainageId, boolean avecRecu) {
        Paiement pa = new Paiement();
        pa.setId("pa1");
        pa.setMontant(new BigDecimal("50"));
        pa.setDatePaiement(LocalDateTime.now());
        pa.setModePaiement(ModePaiement.CARTE);
        pa.setStatut(StatutPaiement.VALIDE);
        pa.setDonId(donId);
        pa.setParrainageId(parrainageId);
        if (avecRecu) {
            Recu recu = new Recu();
            recu.setNumero("REC-2026-PA1");
            recu.setMontant(pa.getMontant());
            recu.setDateEmission(LocalDateTime.now());
            pa.setRecu(recu);
        }
        return pa;
    }

    @Test
    void enregistrerUnPaiementGenereUnRecuAvecUnNumeroUnique() {
        Paiement nouveau = paiement("d1", null, false);
        nouveau.setId(null);

        Paiement resultat = service.enregistrerAvecRecu(nouveau);

        assertThat(resultat.getRecu()).isNotNull();
        int annee = resultat.getRecu().getDateEmission().getYear();
        assertThat(resultat.getRecu().getNumero()).isEqualTo("REC-" + annee + "-6B2E8FE8ABC");
        assertThat(resultat.getRecu().getMontant()).isEqualByComparingTo("50");
        verify(paiementRepository, times(2)).save(any(Paiement.class));
    }

    @Test
    void leRecuDUnPaiementInconnuDonne404() {
        when(paiementRepository.findById("x")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getRecuDuPaiement("x"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void unPaiementSansRecuDonne404() {
        when(paiementRepository.findById("pa1")).thenReturn(Optional.of(paiement("d1", null, false)));

        assertThatThrownBy(() -> service.getRecuDuPaiement("pa1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void leRecuDUnDonRetrouveLeDonateurDansLesDons() {
        Don d = new Don();
        d.setId("d1");
        d.setDonateurId("kc-amine");
        when(paiementRepository.findById("pa1")).thenReturn(Optional.of(paiement("d1", null, true)));
        when(donRepository.findById("d1")).thenReturn(Optional.of(d));

        RecuResponse recu = service.getRecuDuPaiement("pa1");

        assertThat(recu).isNotNull();
        verify(donRepository).findById("d1");
        verifyNoInteractions(parrainageRepository);
    }

    @Test
    void leRecuDUnParrainageRetrouveLeDonateurDansLesParrainages() {
        Parrainage p = new Parrainage();
        p.setId("p1");
        p.setDonateurId("kc-amine");
        when(paiementRepository.findById("pa1")).thenReturn(Optional.of(paiement(null, "p1", true)));
        when(parrainageRepository.findById("p1")).thenReturn(Optional.of(p));

        RecuResponse recu = service.getRecuDuPaiement("pa1");

        assertThat(recu).isNotNull();
        verify(parrainageRepository).findById("p1");
        verifyNoInteractions(donRepository);
    }
}