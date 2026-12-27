package com.awd.dons.repository;

import com.awd.dons.entity.Parrainage;
import com.awd.dons.entity.StatutParrainage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Collection;
import java.util.List;

public interface ParrainageRepository extends MongoRepository<Parrainage, String> {

    boolean existsByDonateurId(String donateurId);

    boolean existsByDonateurIdAndAnimalIdAndStatutIn(String donateurId, Long animalId,
                                                     Collection<StatutParrainage> statuts);

    List<Parrainage> findByAnimalIdAndStatutIn(Long animalId, Collection<StatutParrainage> statuts);

    List<Parrainage> findByDonateurIdOrderByDateDebutDesc(String donateurId);

    List<Parrainage> findByAnimalIdOrderByDateDebutDesc(Long animalId);

    List<Parrainage> findByStatutOrderByDateDebutDesc(StatutParrainage statut);

    List<Parrainage> findByAnimalIdAndStatutOrderByDateDebutDesc(Long animalId, StatutParrainage statut);

    List<Parrainage> findAllByOrderByDateDebutDesc();

    default List<Parrainage> rechercher(Long animalId, StatutParrainage statut) {
        if (animalId != null && statut != null) {
            return findByAnimalIdAndStatutOrderByDateDebutDesc(animalId, statut);
        }
        if (animalId != null) {
            return findByAnimalIdOrderByDateDebutDesc(animalId);
        }
        if (statut != null) {
            return findByStatutOrderByDateDebutDesc(statut);
        }
        return findAllByOrderByDateDebutDesc();
    }
}