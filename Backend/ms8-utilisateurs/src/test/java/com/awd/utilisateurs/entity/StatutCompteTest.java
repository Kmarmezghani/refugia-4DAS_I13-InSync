package com.awd.utilisateurs.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

/** Cycle de vie d'un compte : ACTIF <-> SUSPENDU, puis DESACTIVE (etat final). */
class StatutCompteTest {

    @ParameterizedTest(name = "{0} -> {1} autorisee")
    @CsvSource({"ACTIF, SUSPENDU", "ACTIF, DESACTIVE", "SUSPENDU, ACTIF", "SUSPENDU, DESACTIVE"})
    void transitionsAutorisees(StatutCompte depart, StatutCompte cible) {
        assertThat(depart.peutPasserA(cible)).isTrue();
    }

    @ParameterizedTest(name = "{0} -> {1} interdite")
    @CsvSource({"ACTIF, ACTIF", "SUSPENDU, SUSPENDU"})
    void transitionsInterdites(StatutCompte depart, StatutCompte cible) {
        assertThat(depart.peutPasserA(cible)).isFalse();
    }

    @Test
    void desactiveEstUnEtatFinal() {
        for (StatutCompte cible : StatutCompte.values()) {
            assertThat(StatutCompte.DESACTIVE.peutPasserA(cible)).isFalse();
        }
    }
}