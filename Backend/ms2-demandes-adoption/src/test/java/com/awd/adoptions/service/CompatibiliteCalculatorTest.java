package com.awd.adoptions.service;

import com.awd.adoptions.client.AnimalDto;
import com.awd.adoptions.entity.ProfilCandidat;
import com.awd.adoptions.entity.TypeLogement;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests unitaires du score de compatibilite (sur 100 points). */
class CompatibiliteCalculatorTest {

    private final CompatibiliteCalculator calculator = new CompatibiliteCalculator();

    @Test
    void profilIdeal_donne100() {
        ProfilCandidat profil = profil(TypeLogement.MAISON, true, true, true, "J'ai deja eu un chien");
        AnimalDto animal = animal("PETIT", 1, true, true);

        assertEquals(100, score(profil, animal));
    }

    @Test
    void grandChienEnAppartementAvecEnfants_donne38() {
        // enfants 0 + autres animaux 20 + energie 10 + taille 0 + experience 8
        ProfilCandidat profil = profil(TypeLogement.APPARTEMENT, false, true, false, null);
        AnimalDto animal = animal("GRAND", 5, false, true);

        assertEquals(38, score(profil, animal));
    }

    @Test
    void animalMoyenEnAppartement_donne88() {
        // enfants 25 + autres animaux 20 + energie 18 + taille 10 + experience 15
        ProfilCandidat profil = profil(TypeLogement.APPARTEMENT, false, false, false, "Un chat");
        AnimalDto animal = animal("MOYEN", 3, true, true);

        assertEquals(88, score(profil, animal));
    }

    @Test
    void autresAnimauxIncompatibles_retire20Points() {
        ProfilCandidat profil = profil(TypeLogement.MAISON, true, false, true, "Un chat");
        AnimalDto animal = animal("PETIT", 1, true, false);

        assertEquals(80, score(profil, animal));
    }

    private int score(ProfilCandidat profil, AnimalDto animal) {
        return calculator.total(calculator.calculer(profil, animal));
    }

    private ProfilCandidat profil(TypeLogement logement, boolean jardin, boolean enfants,
                                  boolean autresAnimaux, String experience) {
        ProfilCandidat p = new ProfilCandidat();
        p.setTypeLogement(logement);
        p.setJardin(jardin);
        p.setEnfants(enfants);
        p.setAutresAnimaux(autresAnimaux);
        p.setExperienceAnimaux(experience);
        return p;
    }

    private AnimalDto animal(String taille, int energie, boolean ententeEnfants, boolean ententeAnimaux) {
        return new AnimalDto(1L, "Max", "CHIEN", taille, energie, ententeEnfants, ententeAnimaux, "DISPONIBLE");
    }
}