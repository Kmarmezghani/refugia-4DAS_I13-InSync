package com.awd.dons.repository;

import com.awd.dons.entity.Don;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface DonRepository extends MongoRepository<Don, String> {

    List<Don> findByDonateurIdOrderByDateDonDesc(String donateurId);

    List<Don> findByAnimalIdOrderByDateDonDesc(Long animalId);

    List<Don> findByAnimalIdAndDonateurIdOrderByDateDonDesc(Long animalId, String donateurId);

    List<Don> findAllByOrderByDateDonDesc();

    boolean existsByDonateurId(String donateurId);

    default List<Don> rechercher(Long animalId, String donateurId) {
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
