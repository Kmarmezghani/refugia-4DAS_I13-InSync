package com.awd.dons.repository;

import com.awd.dons.entity.Paiement;
import com.awd.dons.entity.StatutPaiement;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaiementRepository extends MongoRepository<Paiement, String> {

    boolean existsByParrainageIdAndStatutAndDatePaiementBetween(
            String parrainageId, StatutPaiement statut, LocalDateTime debut, LocalDateTime fin);

    List<Paiement> findByParrainageIdOrderByDatePaiementDesc(String parrainageId);

    Optional<Paiement> findFirstByDonIdOrderByDatePaiementDesc(String donId);

    List<Paiement> findByStatutAndDatePaiementBetween(
            StatutPaiement statut, LocalDateTime debut, LocalDateTime fin);
}