package com.awd.visites.repository;

import com.awd.visites.entity.StatutVisite;
import com.awd.visites.entity.Visite;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VisiteRepository extends JpaRepository<Visite, Long> {

    List<Visite> findByVisiteurId(String visiteurId);

    List<Visite> findByCreneauId(Long creneauId);

    List<Visite> findByCreneauIdAndStatut(Long creneauId, StatutVisite statut);

    List<Visite> findByAnimalId(Long animalId);

    List<Visite> findByVisiteurIdAndAnimalId(String visiteurId, Long animalId);

    List<Visite> findByAnimalIdAndStatut(Long animalId, StatutVisite statut);
}