package com.awd.dons.repository;

import com.awd.dons.entity.Parrainage;
import com.awd.dons.entity.StatutParrainage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
class ParrainageRepositoryTest {

    @Configuration
    @EnableMongoRepositories(basePackageClasses = ParrainageRepository.class)
    static class Config {
    }

    private static final List<StatutParrainage> EN_COURS = List.of(StatutParrainage.ACTIF, StatutParrainage.SUSPENDU);

    @Autowired
    ParrainageRepository repository;

    @BeforeEach
    void viderLaBase() {
        repository.deleteAll();
    }

    private Parrainage enregistrer(String donateurId, Long animalId, StatutParrainage statut, LocalDate debut) {
        Parrainage p = new Parrainage();
        p.setDonateurId(donateurId);
        p.setAnimalId(animalId);
        p.setMontantMensuel(new BigDecimal("50.00"));
        p.setDateDebut(debut);
        p.setStatut(statut);
        return repository.save(p);
    }

    @Test
    void unParrainageActifEstTrouveCommeDoublon() {
        enregistrer("kc-amine", 1L, StatutParrainage.ACTIF, LocalDate.now());

        assertThat(repository.existsByDonateurIdAndAnimalIdAndStatutIn("kc-amine", 1L, EN_COURS)).isTrue();
    }

    @Test
    void unParrainageTermineNEstPasUnDoublon() {
        enregistrer("kc-amine", 1L, StatutParrainage.TERMINE, LocalDate.now());

        assertThat(repository.existsByDonateurIdAndAnimalIdAndStatutIn("kc-amine", 1L, EN_COURS)).isFalse();
    }

    @Test
    void seulsLesParrainagesEnCoursDeLAnimalSontRetrouves() {
        enregistrer("kc-amine", 1L, StatutParrainage.ACTIF, LocalDate.now());
        enregistrer("kc-ahmed", 1L, StatutParrainage.SUSPENDU, LocalDate.now());
        enregistrer("kc-sara", 1L, StatutParrainage.TERMINE, LocalDate.now());
        enregistrer("kc-amine", 2L, StatutParrainage.ACTIF, LocalDate.now());

        List<Parrainage> enCours = repository.findByAnimalIdAndStatutIn(1L, EN_COURS);

        assertThat(enCours).extracting(Parrainage::getDonateurId)
                .containsExactlyInAnyOrder("kc-amine", "kc-ahmed");
    }

    @Test
    void mesParrainagesNeRenvoieQueCeuxDuDonateurDuPlusRecentAuPlusAncien() {
        enregistrer("kc-amine", 1L, StatutParrainage.TERMINE, LocalDate.now().minusMonths(6));
        enregistrer("kc-amine", 2L, StatutParrainage.ACTIF, LocalDate.now());
        enregistrer("kc-ahmed", 3L, StatutParrainage.ACTIF, LocalDate.now());

        List<Parrainage> mesParrainages = repository.findByDonateurIdOrderByDateDebutDesc("kc-amine");

        assertThat(mesParrainages).extracting(Parrainage::getAnimalId).containsExactly(2L, 1L);
    }
}