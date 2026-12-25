package com.awd.dons.service;

import com.awd.dons.common.exception.BadRequestException;
import com.awd.dons.dto.StatsDonsResponse;
import com.awd.dons.dto.StatsDonsResponse.AnimalSoutenu;
import com.awd.dons.entity.Don;
import com.awd.dons.entity.Paiement;
import com.awd.dons.entity.Parrainage;
import com.awd.dons.entity.StatutDon;
import com.awd.dons.entity.StatutPaiement;
import com.awd.dons.repository.DonRepository;
import com.awd.dons.repository.PaiementRepository;
import com.awd.dons.repository.ParrainageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatsService {

    private static final int TOP = 5;

    private final PaiementRepository paiementRepository;
    private final DonRepository donRepository;
    private final ParrainageRepository parrainageRepository;

    public StatsDonsResponse statistiques(LocalDate debut, LocalDate fin) {
        if (debut.isAfter(fin)) {
            throw new BadRequestException("La date de début doit être avant la date de fin");
        }

        List<Paiement> paiementsValides = paiementRepository
                .findByStatutAndDatePaiementBetween(StatutPaiement.VALIDE, debut.atStartOfDay(), fin.atTime(LocalTime.MAX));

        Set<String> donIds = paiementsValides.stream()
                .map(Paiement::getDonId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<String> parrainageIds = paiementsValides.stream()
                .map(Paiement::getParrainageId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<String, Don> dons = donRepository.findAllById(donIds).stream()
                .collect(Collectors.toMap(Don::getId, Function.identity()));
        Map<String, Parrainage> parrainages = parrainageRepository.findAllById(parrainageIds).stream()
                .collect(Collectors.toMap(Parrainage::getId, Function.identity()));

        List<Paiement> paiements = paiementsValides.stream()
                .filter(p -> p.getDonId() == null
                        || (dons.get(p.getDonId()) != null && dons.get(p.getDonId()).getStatut() != StatutDon.ANNULE))
                .toList();

        BigDecimal total = BigDecimal.ZERO;
        long nbDons = 0;
        long nbPaiementsParrainage = 0;
        Map<Long, BigDecimal> parAnimal = new HashMap<>();

        for (Paiement p : paiements) {
            total = total.add(p.getMontant());
            Long animalId = null;
            if (p.getDonId() != null) {
                nbDons++;
                animalId = dons.get(p.getDonId()).getAnimalId();
            } else if (p.getParrainageId() != null) {
                nbPaiementsParrainage++;
                Parrainage parrainage = parrainages.get(p.getParrainageId());
                if (parrainage != null) {
                    animalId = parrainage.getAnimalId();
                }
            }
            if (animalId != null) {
                parAnimal.merge(animalId, p.getMontant(), BigDecimal::add);
            }
        }

        List<AnimalSoutenu> top = parAnimal.entrySet().stream()
                .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
                .limit(TOP)
                .map(e -> new AnimalSoutenu(e.getKey(), e.getValue()))
                .toList();

        return new StatsDonsResponse(debut, fin, total, nbDons, nbPaiementsParrainage, top);
    }
}