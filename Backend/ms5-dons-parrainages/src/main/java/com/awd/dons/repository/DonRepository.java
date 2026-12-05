package com.awd.dons.repository;

import com.awd.dons.entity.Don;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface DonRepository extends MongoRepository<Don, String> {

    List<Don> findByDonateurIdOrderByDateDonDesc(Long donateurId);

    List<Don> findByAnimalIdOrderByDateDonDesc(Long animalId);

    List<Don> findByAnimalIdAndDonateurIdOrderByDateDonDesc(Long animalId, Long donateurId);

    List<Don> findAllByOrderByDateDonDesc();

    boolean existsByDonateurId(Long donateurId);

    default List<Don> rechercher(Long animalId, Long donateurId) {
        if (animalId != null && donateurId != null) {
            return findByAnimalIdAndDonateurIdOrderByDateDonDesc(animalId, donateurId);
        }
        if (animalId != null) {
            return findByAnimalIdOrderByDateDonDesc(animalId);
        }
        if (donateurId != null) {
            return findByDonateurIdOrderByDateDonDesc(donateurId);
        }
        return findAllByOrderByDateDonDesc();
    }
}