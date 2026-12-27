package com.awd.visites.repository;

import com.awd.visites.entity.Creneau;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface CreneauRepository extends JpaRepository<Creneau, Long> {

    List<Creneau> findByDateAndPlacesRestantesGreaterThanOrderByHeureDebut(LocalDate date, int places);
    List<Creneau> findByDateGreaterThanEqualAndPlacesRestantesGreaterThanOrderByDateAscHeureDebutAsc(LocalDate date, int places);

    // Un autre creneau chevauche-t-il la plage [debut, fin[ ce jour-la ?
    boolean existsByDateAndHeureDebutLessThanAndHeureFinGreaterThan(LocalDate date, LocalTime fin, LocalTime debut);
    boolean existsByDateAndHeureDebutLessThanAndHeureFinGreaterThanAndIdNot(LocalDate date, LocalTime fin, LocalTime debut, Long id);
}