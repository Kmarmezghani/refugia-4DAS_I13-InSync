package com.awd.visites.repository;

import com.awd.visites.entity.Inscription;
import com.awd.visites.entity.StatutInscription;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InscriptionRepository extends JpaRepository<Inscription, Long> {

    List<Inscription> findByEvenementIdOrderByDateInscriptionAsc(Long evenementId);
    boolean existsByEvenementIdAndParticipantIdAndStatut(Long evenementId, String participantId, StatutInscription statut);

    boolean existsByEvenementIdAndParticipantIdAndStatutIn(Long evenementId, String participantId, Collection<StatutInscription> statuts);

    List<Inscription> findByParticipantIdAndStatutIn(String participantId, Collection<StatutInscription> statuts);

    Optional<Inscription> findFirstByEvenementIdAndStatutOrderByDateInscriptionAsc(Long evenementId, StatutInscription statut);
}