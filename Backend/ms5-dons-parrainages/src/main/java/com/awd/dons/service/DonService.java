package com.awd.dons.service;

import com.awd.dons.client.AnimalClient;
import com.awd.dons.common.exception.ConflictException;
import com.awd.dons.common.exception.ResourceNotFoundException;
import com.awd.dons.common.security.EmailConnecte;
import com.awd.dons.dto.DonRequest;
import com.awd.dons.dto.DonResponse;
import com.awd.dons.dto.PaiementDonRequest;
import com.awd.dons.dto.PaiementResponse;
import com.awd.dons.entity.Don;
import com.awd.dons.entity.Paiement;
import com.awd.dons.entity.Recu;
import com.awd.dons.entity.StatutDon;
import com.awd.dons.entity.StatutPaiement;
import com.awd.dons.event.EventPublisher;
import com.awd.dons.mapper.DonMapper;
import com.awd.dons.mapper.PaiementMapper;
import com.awd.dons.repository.DonRepository;
import com.awd.dons.repository.PaiementRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DonService {

    private final DonRepository donRepository;
    private final PaiementRepository paiementRepository;
    private final PaiementService paiementService;
    private final AnimalClient animalClient;
    private final UtilisateurVerifier utilisateurVerifier;
    private final EventPublisher eventPublisher;

    public DonResponse creer(DonRequest req) {
        utilisateurVerifier.verifierDonateur(req.donateurId());

        if (req.animalId() != null) {
            verifierAnimal(req.animalId());
        }

        Don don = new Don();
        don.setDonateurId(req.donateurId());
        don.setDonateurEmail(EmailConnecte.pour(req.donateurId()));
        don.setAnimalId(req.animalId());
        don.setMontant(req.montant());
        don.setMessage(req.message());
        don.setDateDon(LocalDateTime.now());
        don.setStatut(StatutDon.EN_ATTENTE);
        don = donRepository.save(don);

        return toResponse(don);
    }

    public List<DonResponse> rechercher(Long animalId, String donateurId) {
        return donRepository.rechercher(animalId, donateurId).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<DonResponse> mesDons(String donateurId) {
        return donRepository.findByDonateurIdOrderByDateDonDesc(donateurId).stream()
                .map(this::toResponse)
                .toList();
    }

    public DonResponse getById(String id) {
        return toResponse(getEntity(id));
    }

    public PaiementResponse payerDon(String id, PaiementDonRequest req) {
        Don don = getEntity(id);
        if (don.getStatut() != StatutDon.EN_ATTENTE) {
            throw new ConflictException("Ce don n'est pas en attente de paiement (statut " + don.getStatut() + ")");
        }

        Paiement paiement = new Paiement();
        paiement.setDonId(don.getId());
        paiement.setMontant(don.getMontant());
        paiement.setModePaiement(req.modePaiement());
        paiement.setDatePaiement(LocalDateTime.now());
        paiement.setStatut(StatutPaiement.VALIDE);
        Paiement enregistre = paiementService.enregistrerAvecRecu(paiement);

        don.setStatut(StatutDon.VALIDE);
        don = donRepository.save(don);

        eventPublisher.donValide(don, enregistre);

        return PaiementMapper.toResponse(enregistre, enregistre.getRecu());
    }

    public DonResponse annuler(String id) {
        Don don = getEntity(id);
        if (don.getStatut() != StatutDon.EN_ATTENTE) {
            throw new ConflictException("Seul un don en attente peut être annulé (statut " + don.getStatut() + ")");
        }
        don.setStatut(StatutDon.ANNULE);
        return toResponse(donRepository.save(don));
    }

    private void verifierAnimal(Long animalId) {
        try {
            animalClient.findById(animalId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Animal " + animalId + " introuvable dans MS1");
        }
    }

    private DonResponse toResponse(Don don) {
        Paiement paiement = paiementRepository.findFirstByDonIdOrderByDatePaiementDesc(don.getId()).orElse(null);
        Recu recu = paiement != null ? paiement.getRecu() : null;
        return DonMapper.toResponse(don, paiement, recu);
    }

    private Don getEntity(String id) {
        return donRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Don " + id + " introuvable"));
    }
}