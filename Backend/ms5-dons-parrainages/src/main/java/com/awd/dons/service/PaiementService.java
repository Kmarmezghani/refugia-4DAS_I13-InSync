package com.awd.dons.service;

import com.awd.dons.common.exception.ResourceNotFoundException;
import com.awd.dons.dto.RecuResponse;
import com.awd.dons.entity.Don;
import com.awd.dons.entity.Donateur;
import com.awd.dons.entity.Paiement;
import com.awd.dons.entity.Parrainage;
import com.awd.dons.entity.Recu;
import com.awd.dons.mapper.PaiementMapper;
import com.awd.dons.repository.DonRepository;
import com.awd.dons.repository.DonateurRepository;
import com.awd.dons.repository.PaiementRepository;
import com.awd.dons.repository.ParrainageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PaiementService {

    private final PaiementRepository paiementRepository;
    private final DonRepository donRepository;
    private final ParrainageRepository parrainageRepository;
    private final DonateurRepository donateurRepository;

    public Paiement enregistrerAvecRecu(Paiement paiement) {
        Paiement enregistre = paiementRepository.save(paiement);

        Recu recu = new Recu();
        recu.setMontant(enregistre.getMontant());
        recu.setDateEmission(LocalDateTime.now());
        recu.setNumero(String.format("REC-%d-%s",
                recu.getDateEmission().getYear(),
                enregistre.getId().toUpperCase()));

        enregistre.setRecu(recu);
        return paiementRepository.save(enregistre);
    }

    public RecuResponse getRecuDuPaiement(String paiementId) {
        Paiement paiement = paiementRepository.findById(paiementId)
                .orElseThrow(() -> new ResourceNotFoundException("Paiement " + paiementId + " introuvable"));
        if (paiement.getRecu() == null) {
            throw new ResourceNotFoundException("Aucun reçu pour le paiement " + paiementId);
        }

        String donateurId = null;
        if (paiement.getDonId() != null) {
            donateurId = donRepository.findById(paiement.getDonId())
                    .map(Don::getDonateurId)
                    .orElse(null);
        } else if (paiement.getParrainageId() != null) {
            donateurId = parrainageRepository.findById(paiement.getParrainageId())
                    .map(Parrainage::getDonateurId)
                    .orElse(null);
        }

        Donateur donateur = donateurId != null
                ? donateurRepository.findById(donateurId).orElse(null)
                : null;

        return PaiementMapper.toRecuResponse(paiement, donateur);
    }
}