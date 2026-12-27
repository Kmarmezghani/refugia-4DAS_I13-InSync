package com.awd.visites.service;

import com.awd.visites.common.exception.ConflictException;
import com.awd.visites.common.exception.ResourceNotFoundException;
import com.awd.visites.common.security.EmailConnecte;
import com.awd.visites.dto.InscriptionRequest;
import com.awd.visites.dto.InscriptionResponse;
import com.awd.visites.entity.Evenement;
import com.awd.visites.entity.Inscription;
import com.awd.visites.entity.StatutEvenement;
import com.awd.visites.entity.StatutInscription;
import com.awd.visites.event.EventPublisher;
import com.awd.visites.mapper.InscriptionMapper;
import com.awd.visites.repository.EvenementRepository;
import com.awd.visites.repository.InscriptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InscriptionService {

    private final InscriptionRepository inscriptionRepository;
    private final EvenementRepository evenementRepository;
    private final InscriptionMapper mapper;
    private final EventPublisher eventPublisher;

    @Transactional
    public InscriptionResponse inscrire(Long evenementId, InscriptionRequest request) {
        Evenement evenement = trouverEvenement(evenementId);
        if (evenement.getStatut() == StatutEvenement.ANNULE) {
            throw new ConflictException("Cet événement est annulé : les inscriptions sont fermées");
        }
        if (inscriptionRepository.existsByEvenementIdAndParticipantIdAndStatutIn(
                evenementId, request.participantId(),
                List.of(StatutInscription.INSCRIT, StatutInscription.EN_ATTENTE))) {
            throw new ConflictException("Vous êtes déjà inscrit à cet événement ou sur sa liste d'attente");
        }
        Inscription inscription = mapper.toEntity(evenementId, request);
        inscription.setParticipantEmail(EmailConnecte.pour(request.participantId()));
        if (evenement.getPlacesRestantes() > 0) {
            inscription.setStatut(StatutInscription.INSCRIT);
            evenement.setPlacesRestantes(evenement.getPlacesRestantes() - 1);
            evenementRepository.save(evenement);
        } else {
            // Événement complet : le participant entre en liste d'attente
            inscription.setStatut(StatutInscription.EN_ATTENTE);
        }
        return mapper.toResponse(inscriptionRepository.save(inscription));
    }

    // Les inscriptions en cours (inscrit ou liste d'attente) d'un participant.
    @Transactional(readOnly = true)
    public List<InscriptionResponse> listerPourParticipant(String participantId) {
        return inscriptionRepository
                .findByParticipantIdAndStatutIn(participantId, List.of(StatutInscription.INSCRIT, StatutInscription.EN_ATTENTE))
                .stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<InscriptionResponse> lister(Long evenementId) {
        trouverEvenement(evenementId);
        return inscriptionRepository.findByEvenementIdOrderByDateInscriptionAsc(evenementId)
                .stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public void desinscrire(Long evenementId, Long inscriptionId) {
        Evenement evenement = trouverEvenement(evenementId);
        Inscription inscription = inscriptionRepository.findById(inscriptionId)
                .filter(i -> i.getEvenementId().equals(evenementId))
                .filter(i -> i.getStatut() != StatutInscription.ANNULEE)
                .orElseThrow(() -> new ResourceNotFoundException("Cette inscription n'existe plus"));

        boolean avaitUnePlace = inscription.getStatut() == StatutInscription.INSCRIT;
        inscription.setStatut(StatutInscription.ANNULEE);
        inscriptionRepository.save(inscription);

        if (avaitUnePlace) {
            // La place libérée va au plus ancien de la liste d'attente, sinon elle redevient libre
            inscriptionRepository
                    .findFirstByEvenementIdAndStatutOrderByDateInscriptionAsc(evenementId, StatutInscription.EN_ATTENTE)
                    .ifPresentOrElse(premier -> {
                        premier.setStatut(StatutInscription.INSCRIT);
                        inscriptionRepository.save(premier);

                        // Événement asynchrone : ListeAttentePromue
                        Map<String, Object> donnees = new HashMap<>();
                        donnees.put("evenementId", evenement.getId());
                        donnees.put("titre", evenement.getTitre());
                        donnees.put("participantId", premier.getParticipantId());
                        if (premier.getParticipantEmail() != null) {
                            donnees.put("participantEmail", premier.getParticipantEmail());
                        }
                        eventPublisher.publier("liste-attente.promue", "ListeAttentePromue", donnees);
                    }, () -> {
                        evenement.setPlacesRestantes(evenement.getPlacesRestantes() + 1);
                        evenementRepository.save(evenement);
                    });
        }
    }

    private Evenement trouverEvenement(Long id) {
        return evenementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cet événement n'existe plus"));
    }
}