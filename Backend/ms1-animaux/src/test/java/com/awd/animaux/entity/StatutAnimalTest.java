package com.awd.animaux.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Transitions de statut du tableau de la section 7.1 du rapport. */
class StatutAnimalTest {

    @ParameterizedTest(name = "{0} -> {1} autorisee")
    @CsvSource({
            "DISPONIBLE, RESERVE", "DISPONIBLE, EN_ACCUEIL", "DISPONIBLE, EN_SOINS", "DISPONIBLE, ADOPTE",
            "RESERVE, DISPONIBLE", "RESERVE, ADOPTE",
            "EN_ACCUEIL, DISPONIBLE", "EN_ACCUEIL, RESERVE", "EN_ACCUEIL, EN_SOINS", "EN_ACCUEIL, ADOPTE",
            "EN_SOINS, DISPONIBLE", "EN_SOINS, EN_ACCUEIL"
    })
    void transitionsAutorisees(StatutAnimal depart, StatutAnimal cible) {
        assertThat(depart.peutPasserA(cible)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} interdite")
    @CsvSource({
            "RESERVE, EN_ACCUEIL", "RESERVE, EN_SOINS",
            "EN_SOINS, RESERVE", "EN_SOINS, ADOPTE",
            "DISPONIBLE, DISPONIBLE"
    })
    void transitionsInterdites(StatutAnimal depart, StatutAnimal cible) {
        assertThat(depart.peutPasserA(cible)).isFalse();
    }

    @Test
    void adopteEstUnEtatFinal() {
        assertThat(StatutAnimal.ADOPTE.suivantsAutorises()).isEmpty();
        for (StatutAnimal cible : StatutAnimal.values()) {
            assertThat(StatutAnimal.ADOPTE.peutPasserA(cible)).isFalse();
        }
    }

    @Test
    void cibleNulleRefusee() {
        assertThat(StatutAnimal.DISPONIBLE.peutPasserA(null)).isFalse();
    }
}