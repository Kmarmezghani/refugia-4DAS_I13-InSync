package com.awd.adoptions.service;

import com.awd.adoptions.client.AnimalDto;
import com.awd.adoptions.dto.CritereScore;
import com.awd.adoptions.entity.ProfilCandidat;
import com.awd.adoptions.entity.TypeLogement;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CompatibiliteCalculator {

    public List<CritereScore> calculer(ProfilCandidat p, AnimalDto a) {
        boolean petitEspace = p.getTypeLogement() == TypeLogement.APPARTEMENT && !p.isJardin();
        return List.of(enfants(p, a), autresAnimaux(p, a), energie(p, a),
                taille(a, petitEspace), experience(p));
    }

    public int total(List<CritereScore> criteres) {
        return criteres.stream().mapToInt(CritereScore::points).sum();
    }

    private CritereScore enfants(ProfilCandidat p, AnimalDto a) {
        if (p.isEnfants() && Boolean.FALSE.equals(a.ententeEnfants())) {
            return new CritereScore("Enfants", 0, 25, "L'animal ne s'entend pas avec les enfants");
        }
        return new CritereScore("Enfants", 25, 25, "Compatible");
    }

    private CritereScore autresAnimaux(ProfilCandidat p, AnimalDto a) {
        if (p.isAutresAnimaux() && Boolean.FALSE.equals(a.ententeAutresAnimaux())) {
            return new CritereScore("Autres animaux", 0, 20, "L'animal ne s'entend pas avec d'autres animaux");
        }
        return new CritereScore("Autres animaux", 20, 20, "Compatible");
    }

    private CritereScore energie(ProfilCandidat p, AnimalDto a) {
        Integer e = a.niveauEnergie();
        if (e == null || e <= 2 || p.isJardin()) {
            return new CritereScore("Énergie", 25, 25, "Niveau d'énergie adapté au logement");
        }
        return new CritereScore("Énergie", e == 3 ? 18 : 10, 25, "Animal énergique sans jardin");
    }

    private CritereScore taille(AnimalDto a, boolean petitEspace) {
        if (petitEspace && "GRAND".equals(a.taille())) {
            return new CritereScore("Taille et logement", 0, 15, "Grand animal en appartement sans jardin");
        }
        if (petitEspace && "MOYEN".equals(a.taille())) {
            return new CritereScore("Taille et logement", 10, 15, "Animal moyen en appartement sans jardin");
        }
        return new CritereScore("Taille et logement", 15, 15, "Taille adaptée");
    }

    private CritereScore experience(ProfilCandidat p) {
        String x = p.getExperienceAnimaux();
        if (x != null && !x.isBlank()) {
            return new CritereScore("Expérience", 15, 15, "Expérience renseignée");
        }
        return new CritereScore("Expérience", 8, 15, "Aucune expérience renseignée");
    }
}