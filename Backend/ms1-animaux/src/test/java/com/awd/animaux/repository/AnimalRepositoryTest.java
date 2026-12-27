package com.awd.animaux.repository;

import com.awd.animaux.entity.Animal;
import com.awd.animaux.entity.Espece;
import com.awd.animaux.entity.Sexe;
import com.awd.animaux.entity.StatutAnimal;
import com.awd.animaux.entity.Taille;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Mapping JPA, filtres et comptages sur une base H2 en memoire. */
@DataJpaTest
@ActiveProfiles("test")
class AnimalRepositoryTest {

    @Autowired
    private AnimalRepository repository;

    @BeforeEach
    void donnees() {
        Animal rex = Animal.nouveau("Rex", Espece.CHIEN, Sexe.MALE, Taille.GRAND, LocalDate.of(2026, 1, 10));
        rex.getFiche().mettreAJour("Tres calme avec les enfants", 2, true, true, null);

        Animal mina = Animal.nouveau("Mina", Espece.CHAT, Sexe.FEMELLE, Taille.PETIT, LocalDate.of(2026, 2, 1));
        mina.changerStatut(StatutAnimal.EN_SOINS, "PERSONNEL", null);

        Animal max = Animal.nouveau("Max", Espece.CHIEN, Sexe.MALE, Taille.MOYEN, LocalDate.of(2026, 3, 5));
        max.changerStatut(StatutAnimal.ADOPTE, "MS2", null);

        repository.saveAll(List.of(rex, mina, max));
        repository.flush();
    }

    private List<Animal> filtrer(Espece espece, StatutAnimal statut, Taille taille, String q) {
        return repository.findAll(AnimalSpecifications.filtrer(espece, statut, taille, q));
    }

    @Test
    void lAnimalEtSaFicheSontEnregistres() {
        Animal rex = filtrer(null, null, null, "rex").get(0);

        assertThat(rex.getId()).isNotNull();
        assertThat(rex.getFiche().getDescription()).isEqualTo("Tres calme avec les enfants");
        assertThat(rex.getHistorique()).hasSize(1);
    }

    @Test
    void sansFiltreDeStatutLesAnimauxAdoptesSontExclus() {
        assertThat(filtrer(null, null, null, null))
                .extracting(Animal::getNom)
                .containsExactlyInAnyOrder("Rex", "Mina");
    }

    @Test
    void filtreParEspeceEtStatut() {
        assertThat(filtrer(Espece.CHIEN, StatutAnimal.DISPONIBLE, null, null))
                .extracting(Animal::getNom)
                .containsExactly("Rex");
        assertThat(filtrer(Espece.CHIEN, StatutAnimal.ADOPTE, null, null))
                .extracting(Animal::getNom)
                .containsExactly("Max");
    }

    @Test
    void rechercheDansLaDescriptionDeLaFiche() {
        assertThat(filtrer(null, null, null, "ENFANTS"))
                .extracting(Animal::getNom)
                .containsExactly("Rex");
    }

    @Test
    void comptageParStatut() {
        List<Object[]> lignes = repository.compterParStatut();

        assertThat(lignes).hasSize(3); // DISPONIBLE, EN_SOINS, ADOPTE : 1 chacun
        assertThat(lignes).allSatisfy(l -> assertThat((Long) l[1]).isEqualTo(1L));
    }

    @Test
    void comptageParEspece() {
        List<Object[]> lignes = repository.compterParEspece();

        assertThat(lignes).anySatisfy(l -> {
            assertThat(l[0]).isEqualTo(Espece.CHIEN);
            assertThat((Long) l[1]).isEqualTo(2L);
        });
    }
}