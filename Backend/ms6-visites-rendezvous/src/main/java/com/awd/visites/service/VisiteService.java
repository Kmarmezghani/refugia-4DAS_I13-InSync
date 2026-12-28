package com.awd.visites.service;

import com.awd.visites.client.AnimalGateway;
import com.awd.visites.client.AnimalDto;
import com.awd.visites.common.exception.ConflictException;
import com.awd.visites.common.exception.ResourceNotFoundException;
import com.awd.visites.common.security.EmailConnecte;
import com.awd.visites.event.DonneesVisite;
import com.awd.visites.dto.VisiteRequest;
import com.awd.visites.dto.VisiteResponse;
import com.awd.visites.entity.Creneau;
import com.awd.visites.entity.StatutVisite;
import com.awd.visites.entity.Visite;
import com.awd.visites.event.EventPublisher;
import com.awd.visites.mapper.VisiteMapper;
import com.awd.visites.repository.CreneauRepository;
import com.awd.visites.repository.VisiteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class VisiteService {

    private final VisiteRepository visiteRepository;
    private final CreneauRepository creneauRepository;
    private final VisiteMapper mapper;
    private final AnimalGateway animalGateway;
    private final EventPublisher eventPublisher;

    @Transactional
    public VisiteResponse creer(String visiteurId, VisiteRequest request) {
        Creneau creneau = creneauRepository.findById(request.creneauId())
                .orElseThrow(() -> new ResourceNotFoundException("Ce créneau n'existe plus"));
        if (creneau.getPlacesRestantes() <= 0) {
            throw new ConflictException("Ce créneau est complet");
        }

        // Appel synchrone à MS1 : l'animal doit exister et être DISPONIBLE
        AnimalDto animal = animalGateway.getAnimal(request.animalId());
        if (!"DISPONIBLE".equals(animal.statut())) {
            throw new ConflictException("Cet animal n'est pas disponible pour une visite pour le moment");
        }

        creneau.reserverPlace();
        creneauRepository.save(creneau);
        creneauRepository.flush();   // detecte tout de suite un conflit de version, avant de publier l'evenement

        Visite visite = mapper.toEntity(visiteurId, request);
        visite.setNomAnimal(animal.nom());
        visite.setEspece(animal.espece());
        visite.setVisiteurEmail(EmailConnecte.pour(visiteurId));
        Visite enregistree = visiteRepository.save(visite);

        // Événement asynchrone : VisiteCréée
        eventPublisher.publier("visite.creee", "VisiteCréée", DonneesVisite.creee(enregistree, creneau.getDate().toString()));
        return mapper.toResponse(enregistree);
    }

    @Transactional(readOnly = true)
    public List<VisiteResponse> lister(String visiteurId, Long animalId) {
        List<Visite> visites;
        if (visiteurId != null && animalId != null) {
            visites = visiteRepository.findByVisiteurIdAndAnimalId(visiteurId, animalId);
        } else if (visiteurId != null) {
            visites = visiteRepository.findByVisiteurId(visiteurId);
        } else if (animalId != null) {
            visites = visiteRepository.findByAnimalId(animalId);
        } else {
            visites = visiteRepository.findAll();
        }
        return visites.stream().map(mapper::toResponse).toList();
    }

    @Transactional
    public void annuler(Long id, String motif, boolean personnel) {
        Visite visite = trouver(id);
        if (visite.getStatut() != StatutVisite.CONFIRMEE) {
            throw new ConflictException("Seule une visite confirmée peut être annulée");
        }
        // Règle des 24 h : un visiteur (CLIENT) ne peut plus annuler moins de 24 h avant la visite.
        if (!personnel) {
            Creneau creneauVisite = creneauRepository.findById(visite.getCreneauId())
                    .orElseThrow(() -> new ResourceNotFoundException("Ce créneau n'existe plus"));
            LocalDateTime debut = LocalDateTime.of(creneauVisite.getDate(), creneauVisite.getHeureDebut());
            if (LocalDateTime.now().isAfter(debut.minusHours(24))) {
                throw new ConflictException("Une visite ne peut plus être annulée moins de 24 h avant son début");
            }
        }
        visite.setStatut(StatutVisite.ANNULEE);
        visite.setMotifAnnulation(motif);
        visiteRepository.save(visite);

        creneauRepository.findById(visite.getCreneauId()).ifPresent(creneau -> {
            creneau.libererPlace();
            creneauRepository.save(creneau);
            creneauRepository.flush();
        });

        // Événement asynchrone : VisiteAnnulée
        eventPublisher.publier("visite.annulee", "VisiteAnnulée", DonneesVisite.annulee(visite, motif));
    }

    @Transactional
    public VisiteResponse marquerEffectuee(Long id) {
        Visite visite = trouver(id);
        if (visite.getStatut() != StatutVisite.CONFIRMEE) {
            throw new ConflictException("Seule une visite confirmée peut être marquée comme effectuée");
        }
        visite.setStatut(StatutVisite.EFFECTUEE);
        return mapper.toResponse(visiteRepository.save(visite));
    }

    @Transactional
    public void annulerVisitesAVenir(Long animalId, String motif) {
        List<Visite> visites = visiteRepository.findByAnimalIdAndStatut(animalId, StatutVisite.CONFIRMEE);
        for (Visite visite : visites) {
            creneauRepository.findById(visite.getCreneauId()).ifPresent(creneau -> {
                if (creneau.getDate().isBefore(LocalDate.now())) {
                    return; // visite passée : on ne touche pas
                }
                visite.setStatut(StatutVisite.ANNULEE);
                visite.setMotifAnnulation(motif);
                visiteRepository.save(visite);
                creneau.libererPlace();
                creneauRepository.save(creneau);
                creneauRepository.flush();

                eventPublisher.publier("visite.annulee", "VisiteAnnulée", DonneesVisite.annulee(visite, motif));
            });
        }
    }
    private Visite trouver(Long id) {
        return visiteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cette visite n'existe plus"));
    }
}
