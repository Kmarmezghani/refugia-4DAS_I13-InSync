package com.awd.ms3_familles.controller;

import com.awd.ms3_familles.entity.FamilleAccueil;
import com.awd.ms3_familles.entity.Placement;
import com.awd.ms3_familles.enums.*;
import com.awd.ms3_familles.repository.FamilleRepository;
import com.awd.ms3_familles.repository.PlacementRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.*;

@RestController
@PreAuthorize("hasAnyRole('ADMIN', 'PERSONNEL')")
public class StatistiquesController {

    private final FamilleRepository familles;
    private final PlacementRepository placements;

    public StatistiquesController(FamilleRepository familles, PlacementRepository placements) {
        this.familles = familles;
        this.placements = placements;
    }

    @GetMapping("/api/familles/statistiques")
    public Map<String, Object> statistiques() {
        int total = 0, occupees = 0;
        Map<String, Integer> libresParEspece = new TreeMap<>();

        for (FamilleAccueil f : familles.findAll()) {
            if (f.getStatut() != StatutFamille.ACTIVE) continue;
            int prises = (int) placements.countByFamilleIdAndStatut(f.getId(), StatutPlacement.EN_COURS);
            total += f.getCapacite();
            occupees += prises;
            int libres = Math.max(f.getCapacite() - prises, 0);
            if (f.getEspecesAcceptees() != null) {
                // une place compte pour chaque espèce que la famille accepte
                f.getEspecesAcceptees().forEach(e -> libresParEspece.merge(e, libres, Integer::sum));
            }
        }

        List<Placement> tous = placements.findAll();
        List<Placement> termines = tous.stream()
                .filter(p -> p.getStatut() == StatutPlacement.TERMINE).toList();
        long adoptions = termines.stream()
                .filter(p -> p.getIssue() == IssuePlacement.ADOPTION).count();
        double duree = termines.stream()
                .filter(p -> p.getDateFinReelle() != null)
                .mapToLong(p -> ChronoUnit.DAYS.between(p.getDateDebut(), p.getDateFinReelle()))
                .average().orElse(0);
        long retard = tous.stream()
                .filter(p -> p.getStatut() == StatutPlacement.EN_COURS
                        && p.getDateFinPrevue() != null
                        && p.getDateFinPrevue().isBefore(LocalDate.now()))
                .count();

        return Map.of(
                "placesTotales", total,
                "placesOccupees", occupees,
                "tauxAdoption", termines.isEmpty() ? 0 : Math.round(adoptions * 100.0 / termines.size()),
                "dureeMoyenne", Math.round(duree),
                "enRetard", retard,
                "placesLibresParEspece", libresParEspece);
    }
}