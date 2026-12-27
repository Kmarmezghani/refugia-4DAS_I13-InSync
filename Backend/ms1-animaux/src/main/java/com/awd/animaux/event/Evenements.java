package com.awd.animaux.event;

import com.awd.animaux.entity.Animal;
import com.awd.animaux.entity.HistoriqueStatut;

import java.util.LinkedHashMap;
import java.util.Map;

/** Les deux événements publiés par MS1 (contrat de la section 7.1). */
public final class Evenements {

    public static final String EXCHANGE = "refuge.events";
    public static final String ANIMAL_CREE = "AnimalCréé";
    public static final String STATUT_MODIFIE = "StatutAnimalModifié";
    public static final String RK_ANIMAL_CREE = "animal.cree";
    public static final String RK_STATUT_MODIFIE = "animal.statut.modifie";

    private Evenements() {
    }

    public static EvenementMetier animalCree(Animal a) {
        return animalCree(a, null);
    }

    /** emailPersonnel : adresse du refuge qui recevra un e-mail de MS7 (absente si non configurée). */
    public static EvenementMetier animalCree(Animal a, String emailPersonnel) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("animalId", a.getId());
        data.put("nom", a.getNom());
        data.put("espece", a.getEspece().name());
        data.put("statut", a.getStatut().name());
        ajouterEmail(data, emailPersonnel);
        return new EvenementMetier(RK_ANIMAL_CREE, EventEnvelope.of(ANIMAL_CREE, data));
    }

    public static EvenementMetier statutModifie(Animal a, HistoriqueStatut h) {
        return statutModifie(a, h, null);
    }

    public static EvenementMetier statutModifie(Animal a, HistoriqueStatut h, String emailPersonnel) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("animalId", a.getId());
        data.put("nom", a.getNom());
        data.put("ancienStatut", h.getAncienStatut().name());
        data.put("nouveauStatut", h.getNouveauStatut().name());
        data.put("origine", h.getOrigine());
        ajouterEmail(data, emailPersonnel);
        return new EvenementMetier(RK_STATUT_MODIFIE, EventEnvelope.of(STATUT_MODIFIE, data));
    }

    private static void ajouterEmail(Map<String, Object> data, String email) {
        if (email != null && !email.isBlank()) {
            data.put("personnelEmail", email.trim());
        }
    }
}