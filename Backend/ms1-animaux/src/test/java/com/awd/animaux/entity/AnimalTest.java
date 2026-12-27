package com.awd.animaux.entity;

import com.awd.animaux.common.exception.ConflitMetierException;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Regles metier de l'entite Animal, sans base ni Spring. */
class AnimalTest {

    private Animal nouvelAnimal() {
        return Animal.nouveau("Rex", Espece.CHIEN, Sexe.MALE, Taille.GRAND, LocalDate.of(2026, 1, 10));
    }

    // ---------- creation ----------

    @Test
    void unNouvelAnimalEstDisponibleAvecUneLigneDHistorique() {
        Animal a = nouvelAnimal();

        assertThat(a.getStatut()).isEqualTo(StatutAnimal.DISPONIBLE);
        assertThat(a.getHistorique()).hasSize(1);
        assertThat(a.getHistorique().get(0).getOrigine()).isEqualTo("CREATION");
        assertThat(a.getHistorique().get(0).getAncienStatut()).isNull();
        assertThat(a.getFiche()).isNotNull();
        assertThat(a.getFiche().isPubliee()).isFalse();
    }

    // ---------- statut et historique ----------

    @Test
    void unChangementDeStatutEcritLHistorique() {
        Animal a = nouvelAnimal();

        HistoriqueStatut ligne = a.changerStatut(StatutAnimal.EN_SOINS, "PERSONNEL", "Visite veterinaire");

        assertThat(a.getStatut()).isEqualTo(StatutAnimal.EN_SOINS);
        assertThat(a.getHistorique()).hasSize(2);
        assertThat(ligne.getAncienStatut()).isEqualTo(StatutAnimal.DISPONIBLE);
        assertThat(ligne.getNouveauStatut()).isEqualTo(StatutAnimal.EN_SOINS);
        assertThat(ligne.getOrigine()).isEqualTo("PERSONNEL");
        assertThat(ligne.getMotif()).isEqualTo("Visite veterinaire");
    }

    @Test
    void adopteVersDisponibleEstRefuse() {
        Animal a = nouvelAnimal();
        a.changerStatut(StatutAnimal.ADOPTE, "MS2", null);

        assertThatThrownBy(() -> a.changerStatut(StatutAnimal.DISPONIBLE, "PERSONNEL", null))
                .isInstanceOf(ConflitMetierException.class);

        // rien n'a change
        assertThat(a.getStatut()).isEqualTo(StatutAnimal.ADOPTE);
        assertThat(a.getHistorique()).hasSize(2);
    }

    @Test
    void unAnimalAdopteNEstPlusVisibleDansLeCatalogue() {
        Animal a = nouvelAnimal();
        assertThat(a.estVisiblePublic()).isTrue();

        a.changerStatut(StatutAnimal.ADOPTE, "MS2", null);

        assertThat(a.estVisiblePublic()).isFalse();
        assertThat(a.dateAdoption()).isNotNull();
    }

    @Test
    void uneFicheNEstSupprimableQueSiElleNAJamaisChangeDeStatut() {
        Animal a = nouvelAnimal();
        assertThat(a.estSupprimable()).isTrue();

        a.changerStatut(StatutAnimal.RESERVE, "PERSONNEL", null);

        assertThat(a.estSupprimable()).isFalse();
    }

    // ---------- photos ----------

    @Test
    void cinqPhotosAuMaximum() {
        Animal a = nouvelAnimal();
        for (int i = 1; i <= Animal.MAX_PHOTOS; i++) {
            a.ajouterPhoto("https://exemple.com/" + i + ".jpg", false);
        }
        assertThat(a.getPhotos()).hasSize(5);

        assertThatThrownBy(() -> a.ajouterPhoto("https://exemple.com/6.jpg", false))
                .isInstanceOf(ConflitMetierException.class);
        assertThat(a.getPhotos()).hasSize(5);
    }

    @Test
    void laPremierePhotoDevientPrincipale() {
        Animal a = nouvelAnimal();

        Photo p = a.ajouterPhoto("https://exemple.com/1.jpg", false);

        assertThat(p.isPrincipale()).isTrue();
    }

    @Test
    void uneNouvellePhotoPrincipaleRemplaceLAncienne() {
        Animal a = nouvelAnimal();
        Photo p1 = a.ajouterPhoto("https://exemple.com/1.jpg", false);
        Photo p2 = a.ajouterPhoto("https://exemple.com/2.jpg", true);

        assertThat(p1.isPrincipale()).isFalse();
        assertThat(p2.isPrincipale()).isTrue();
    }

    @Test
    void retirerLaPhotoPrincipaleEnDesigneUneAutre() {
        Animal a = nouvelAnimal();
        Photo p1 = a.ajouterPhoto("https://exemple.com/1.jpg", false);
        Photo p2 = a.ajouterPhoto("https://exemple.com/2.jpg", false);

        a.retirerPhoto(p1);

        assertThat(a.getPhotos()).containsExactly(p2);
        assertThat(p2.isPrincipale()).isTrue();
    }

    // ---------- publication de la fiche ----------

    @Test
    void publicationRefuseeSansDescription() {
        Animal a = nouvelAnimal();
        a.ajouterPhoto("https://exemple.com/1.jpg", false);

        assertThatThrownBy(a::publierFiche).isInstanceOf(ConflitMetierException.class);
        assertThat(a.getFiche().isPubliee()).isFalse();
    }

    @Test
    void publicationRefuseeSansPhoto() {
        Animal a = nouvelAnimal();
        a.getFiche().mettreAJour("Chien tres calme", 2, true, true, null);

        assertThatThrownBy(a::publierFiche).isInstanceOf(ConflitMetierException.class);
        assertThat(a.getFiche().isPubliee()).isFalse();
    }

    @Test
    void publicationAccepteeAvecDescriptionEtPhoto() {
        Animal a = nouvelAnimal();
        a.getFiche().mettreAJour("Chien tres calme", 2, true, true, null);
        a.ajouterPhoto("https://exemple.com/1.jpg", false);

        a.publierFiche();
        assertThat(a.getFiche().isPubliee()).isTrue();

        a.retirerFiche();
        assertThat(a.getFiche().isPubliee()).isFalse();
    }
}