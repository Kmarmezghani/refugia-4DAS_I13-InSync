package com.awd.dons.repository;

import com.awd.dons.entity.Don;
import com.awd.dons.entity.StatutDon;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataMongoTest
class DonRepositoryTest {

    @Configuration
    @EnableMongoRepositories(basePackageClasses = DonRepository.class)
    static class Config {
    }

    @Autowired
    DonRepository repository;

    @BeforeEach
    void viderLaBase() {
        repository.deleteAll();
    }

    private Don enregistrer(String donateurId, Long animalId, String montant, LocalDateTime date) {
        Don d = new Don();
        d.setDonateurId(donateurId);
        d.setAnimalId(animalId);
        d.setMontant(new BigDecimal(montant));
        d.setStatut(StatutDon.EN_ATTENTE);
        d.setDateDon(date);
        return repository.save(d);
    }

    @Test
    void mesDonsNeRenvoieQueLesDonsDuDonateur() {
        enregistrer("kc-amine", 1L, "20", LocalDateTime.now().minusDays(1));
        enregistrer("kc-ahmed", 1L, "40", LocalDateTime.now());

        List<Don> dons = repository.findByDonateurIdOrderByDateDonDesc("kc-amine");

        assertThat(dons).hasSize(1);
        assertThat(dons.get(0).getDonateurId()).isEqualTo("kc-amine");
    }
}