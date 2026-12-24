package com.awd.visites.event;

import com.awd.visites.entity.Visite;

import java.util.HashMap;
import java.util.Map;

/** Contenu des evenements visite.creee et visite.annulee (l'e-mail n'y est que s'il est connu). */
public final class DonneesVisite {

    private DonneesVisite() {
    }

    public static Map<String, Object> creee(Visite visite, String date) {
        Map<String, Object> donnees = base(visite);
        donnees.put("date", date);
        return donnees;
    }

    public static Map<String, Object> annulee(Visite visite, String motif) {
        Map<String, Object> donnees = base(visite);
        donnees.put("motif", motif != null ? motif : "");
        return donnees;
    }

    private static Map<String, Object> base(Visite visite) {
        Map<String, Object> donnees = new HashMap<>();
        donnees.put("visiteId", visite.getId());
        donnees.put("visiteurId", visite.getVisiteurId());
        donnees.put("animalId", visite.getAnimalId());
        if (visite.getVisiteurEmail() != null) {
            donnees.put("visiteurEmail", visite.getVisiteurEmail());
        }
        return donnees;
    }
}
