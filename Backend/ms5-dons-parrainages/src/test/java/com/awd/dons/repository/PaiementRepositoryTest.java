package com.awd.dons.repository;

import com.awd.dons.entity.ModePaiement;
import com.awd.dons.entity.Paiement;
import com.awd.dons.entity.Recu;
import com.awd.dons.entity.StatutPaiement;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
class PaiementRepositoryTest {

    @Configuration
    @EnableMongoRepositories(basePackageClasses = PaiementRepository.class)
    static class Config {
    }

    @Autowired
    PaiementRepository repository;

    private final LocalDateTime debutMois = LocalDate.now().withDayOfMonth(1).atStartOfDay();
    private final LocalDateTime finMois = debutMois.plusMonths(1).minusNanos(1);

    @BeforeEach
    void viderLaBase() {
        repository.deleteAll();
    }

    private Paiement enregistrer(String donId, String parrainageId, StatutPaiement statut, LocalDateTime date) {
        Paiement pa = new Paiement();
        pa.setDonId(donId);
        pa.setParrainageId(parrainageId);
        pa.setMontant(new BigDecimal("50.00"));
        pa.setModePaiement(ModePaiement.CARTE);
        pa.setStatut(statut);
        pa.setDatePaiement(date);
        return repository.save(pa);
    }

    @Test
    void unPaiementValideCeMoisEstDetecte() {
        enregistrer(null, "p1", StatutPaiement.VALIDE, debutMois.plusDays(2));

        assertThat(repository.existsByParrainageIdAndStatutAndDatePaiementBetween(
                "p1", StatutPaiement.VALIDE, debutMois, finMois)).isTrue();
    }

    @Test
    void unPaiementDuMoisDernierNeBloquePasLeMoisEnCours() {
        enregistrer(null, "p1", StatutPaiement.VALIDE, debutMois.minusDays(3));

        assertThat(repository.existsByParrainageIdAndStatutAndDatePaiementBetween(
                "p1", StatutPaiement.VALIDE, debutMois, finMois)).isFalse();
    }

    @Test
    void leRecuEstEnregistreDansLePaiement() {
        Paiement pa = enregistrer("d1", null, StatutPaiement.VALIDE, LocalDateTime.now());
        Recu recu = new Recu();
        recu.setNumero("REC-2026-TEST");
        recu.setMontant(new BigDecimal("50.00"));
        recu.setDateEmission(LocalDateTime.now());
        pa.setRecu(recu);
        repository.save(pa);

        Paiement relu = repository.findById(pa.getId()).orElseThrow();

        assertThat(relu.getRecu()).isNotNull();
        assertThat(relu.getRecu().getNumero()).isEqualTo("REC-2026-TEST");
    }
}