package com.awd.dons.service;

import com.awd.dons.client.AnimalClient;
import com.awd.dons.common.exception.ConflictException;
import com.awd.dons.common.exception.ResourceNotFoundException;
import com.awd.dons.common.security.EmailConnecte;
import com.awd.dons.dto.*;
import com.awd.dons.entity.*;
import com.awd.dons.event.EventPublisher;
import com.awd.dons.mapper.PaiementMapper;
import com.awd.dons.mapper.ParrainageMapper;
import com.awd.dons.repository.PaiementRepository;
import com.awd.dons.repository.ParrainageRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ParrainageService {

    private static final List<StatutParrainage> EN_COURS = List.of(StatutParrainage.ACTIF, StatutParrainage.SUSPENDU);
    private static final String MOTIF_ADOPTION = "L'animal a été adopté";
    private static final String MOTIF_PAR_DEFAUT = "Parrainage terminé par le refuge";

    private final ParrainageRepository parrainageRepository;
    private final PaiementRepository paiementRepository;
    private final PaiementService paiementService;
    private final AnimalClient animalClient;
    private final UtilisateurVerifier utilisateurVerifier;
    private final EventPublisher eventPublisher;

    public ParrainageResponse creer(ParrainageRequest req) {
        String donateurId = req.donateurId();
        utilisateurVerifier.verifierDonateur(donateurId);

        AnimalDTO animal = getAnimalOrThrow(req.animalId());

        if ("ADOPTE".equals(animal.statut())) {
            throw new ConflictException("L'animal " + animal.id() + " est déjà adopté, il ne peut pas être parrainé");
        }

        if (parrainageRepository.existsByDonateurIdAndAnimalIdAndStatutIn(donateurId, req.animalId(), EN_COURS)) {
            throw new ConflictException("Ce donateur parraine déjà l'animal " + req.animalId());
        }

        Parrainage p = new Parrainage();
        p.setDonateurId(donateurId);
        p.setDonateurEmail(EmailConnecte.pour(donateurId));
        p.setAnimalId(req.animalId());
        p.setMontantMensuel(req.montantMensuel());
        p.setDateDebut(LocalDate.now());
        p.setStatut(StatutParrainage.ACTIF);
        p = parrainageRepository.save(p);

        eventPublisher.parrainageCree(p);

        return ParrainageMapper.toResponse(p);
    }

    public List<ParrainageResponse> rechercher(Long animalId, StatutParrainage statut) {
        return parrainageRepository.rechercher(animalId, statut).stream()
                .map(ParrainageMapper::toResponse)
                .toList();
    }

    public List<ParrainageResponse> mesParrainages(String donateurId) {
        return parrainageRepository.findByDonateurIdOrderByDateDebutDesc(donateurId).stream()
                .map(ParrainageMapper::toResponse)
                .toList();
    }

    public ParrainageResponse getById(String id) {
        return ParrainageMapper.toResponse(getEntity(id));
    }

    public ParrainageResponse changerStatut(String id, ChangementStatutRequest req) {
        Parrainage p = getEntity(id);
        StatutParrainage actuel = p.getStatut();
        StatutParrainage nouveau = req.statut();

        if (actuel == StatutParrainage.TERMINE) {
            throw new ConflictException("Le parrainage " + id + " est déjà terminé");
        }
        if (actuel == nouveau) {
            throw new ConflictException("Le parrainage est déjà au statut " + actuel);
        }

        p.setStatut(nouveau);
        if (nouveau == StatutParrainage.TERMINE) {
            p.setDateFin(LocalDate.now());
        }
        p = parrainageRepository.save(p);

        if (nouveau == StatutParrainage.TERMINE) {
            String motif = (req.motif() == null || req.motif().isBlank()) ? MOTIF_PAR_DEFAUT : req.motif();
            eventPublisher.parrainageTermine(p, motif);
        }

        return ParrainageMapper.toResponse(p);
    }

    public PaiementResponse payerMois(String id, PaiementParrainageRequest req) {
        Parrainage p = getEntity(id);
        if (p.getStatut() != StatutParrainage.ACTIF) {
            throw new ConflictException("Le parrainage n'est pas actif (statut " + p.getStatut() + ")");
        }

        LocalDateTime debutMois = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        LocalDateTime finMois = debutMois.plusMonths(1).minusNanos(1);
        if (paiementRepository.existsByParrainageIdAndStatutAndDatePaiementBetween(
                id, StatutPaiement.VALIDE, debutMois, finMois)) {
            throw new ConflictException("Le mois en cours est déjà payé pour ce parrainage");
        }

        Paiement paiement = new Paiement();
        paiement.setParrainageId(p.getId());
        paiement.setMontant(p.getMontantMensuel());
        paiement.setModePaiement(req.modePaiement());
        paiement.setDatePaiement(LocalDateTime.now());
        paiement.setStatut(StatutPaiement.VALIDE);
        Paiement enregistre = paiementService.enregistrerAvecRecu(paiement);

        return PaiementMapper.toResponse(enregistre, enregistre.getRecu());
    }

    public List<PaiementResponse> paiements(String id) {
        getEntity(id);
        return paiementRepository.findByParrainageIdOrderByDatePaiementDesc(id).stream()
                .map(pa -> PaiementMapper.toResponse(pa, pa.getRecu()))
                .toList();
    }

    public List<ParrainageResponse> parrainsDeLAnimal(Long animalId) {
        return parrainageRepository.findByAnimalIdAndStatutIn(animalId, List.of(StatutParrainage.ACTIF)).stream()
                .map(ParrainageMapper::toResponse)
                .toList();
    }

    public int terminerPourAdoption(Long animalId) {
        List<Parrainage> enCours = parrainageRepository.findByAnimalIdAndStatutIn(animalId, EN_COURS);
        for (Parrainage p : enCours) {
            p.setStatut(StatutParrainage.TERMINE);
            p.setDateFin(LocalDate.now());
        }
        List<Parrainage> sauvegardes = parrainageRepository.saveAll(enCours);
        sauvegardes.forEach(p -> eventPublisher.parrainageTermine(p, MOTIF_ADOPTION));
        return sauvegardes.size();
    }

    private Parrainage getEntity(String id) {
        return parrainageRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Parrainage " + id + " introuvable"));
    }

    private AnimalDTO getAnimalOrThrow(Long animalId) {
        try {
            return animalClient.findById(animalId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Animal " + animalId + " introuvable dans MS1");
        }
    }
}