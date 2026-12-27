package com.awd.animaux.event;

import com.awd.animaux.entity.Animal;
import com.awd.animaux.entity.Espece;
import com.awd.animaux.entity.HistoriqueStatut;
import com.awd.animaux.entity.Sexe;
import com.awd.animaux.entity.StatutAnimal;
import com.awd.animaux.entity.Taille;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Contenu des événements envoyés à MS6 et MS7. */
class EvenementsTest {

    private Animal animal() {
        return Animal.nouveau("Rex", Espece.CHIEN, Sexe.MALE, Taille.GRAND, LocalDate.of(2026, 1, 10));
    }

    @Test
    void lAdresseDuRefugeEstAjouteeQuandElleEstConfiguree() {
        EvenementMetier e = Evenements.animalCree(animal(), "refuge@exemple.tn");

        assertThat(e.routingKey()).isEqualTo("animal.cree");
        assertThat(e.envelope().data())
                .containsEntry("nom", "Rex")
                .containsEntry("personnelEmail", "refuge@exemple.tn");
    }

    @Test
    void sansAdresseLEvenementResteCommeAvant() {
        EvenementMetier e = Evenements.animalCree(animal(), "");

        assertThat(e.envelope().data()).doesNotContainKey("personnelEmail");
    }

    @Test
    void leChangementDeStatutContientLeNomEtLesDeuxStatuts() {
        Animal a = animal();
        HistoriqueStatut ligne = a.changerStatut(StatutAnimal.ADOPTE, "MS2", null);

        EvenementMetier e = Evenements.statutModifie(a, ligne, "refuge@exemple.tn");

        assertThat(e.routingKey()).isEqualTo("animal.statut.modifie");
        assertThat(e.envelope().data())
                .containsEntry("nom", "Rex")
                .containsEntry("ancienStatut", "DISPONIBLE")
                .containsEntry("nouveauStatut", "ADOPTE")
                .containsEntry("origine", "MS2")
                .containsEntry("personnelEmail", "refuge@exemple.tn");
    }
}