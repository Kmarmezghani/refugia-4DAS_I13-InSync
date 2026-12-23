package com.awd.ms3_familles.service;

import com.awd.ms3_familles.Client.AnimalClient;
import com.awd.ms3_familles.common.exception.ConflictException;
import com.awd.ms3_familles.common.exception.ResourceNotFoundException;
import com.awd.ms3_familles.common.exception.ServiceIndisponibleException;
import com.awd.ms3_familles.dto.PlacementRequest;
import com.awd.ms3_familles.entity.FamilleAccueil;
import com.awd.ms3_familles.entity.Placement;
import com.awd.ms3_familles.enums.IssuePlacement;
import com.awd.ms3_familles.enums.StatutFamille;
import com.awd.ms3_familles.enums.StatutPlacement;
import com.awd.ms3_familles.mapper.PlacementMapper;
import com.awd.ms3_familles.repository.FamilleRepository;
import com.awd.ms3_familles.repository.PlacementRepository;
import feign.FeignException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Service
public class PlacementService {

    private final PlacementRepository placementRepository;
    private final FamilleRepository familleRepository;
    private final AnimalClient animalClient;
    private final PlacementMapper mapper;

    public PlacementService(PlacementRepository placementRepository,
                            FamilleRepository familleRepository,
                            AnimalClient animalClient,
                            PlacementMapper mapper) {
        this.placementRepository = placementRepository;
        this.familleRepository = familleRepository;
        this.animalClient = animalClient;
        this.mapper = mapper;
    }

    public Placement creerPlacement(PlacementRequest request) {
        FamilleAccueil famille = familleRepository.findById(request.familleId())
                .orElseThrow(() -> new ResourceNotFoundException("Famille introuvable"));

        if (famille.getStatut() != StatutFamille.ACTIVE) {
            throw new ConflictException("La famille n'est pas active");
        }

        List<Placement> placementsActifs = placementRepository.findByFamilleId(famille.getId())
                .stream()
                .filter(p -> p.getStatut() == StatutPlacement.EN_COURS)
                .toList();

        if (placementsActifs.size() >= famille.getCapacite()) {
            throw new ConflictException("La famille est pleine");
        }

        boolean animalDejaPlace = placementRepository
                .findByAnimalIdAndStatut(request.animalId(), StatutPlacement.EN_COURS)
                .isPresent();

        if (animalDejaPlace) {
            throw new ConflictException("Cet animal est déjà dans une famille d'accueil");
        }

        Map<String, Object> animal;
        try {
            animal = animalClient.getAnimalById(request.animalId());
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("L'animal avec l'id " + request.animalId() + " n'existe pas dans MS1");
        } catch (FeignException e) {
            throw new ServiceIndisponibleException("Erreur de communication avec MS1 (Service indisponible)");
        }

        if (animal == null || !"DISPONIBLE".equals(animal.get("statut"))) {
            throw new ConflictException("L'animal n'est pas disponible pour un placement");
        }

        String espece = animal.get("espece") != null ? animal.get("espece").toString() : null;
        if (espece == null || famille.getEspecesAcceptees() == null
                || !famille.getEspecesAcceptees().contains(espece)) {
            throw new ConflictException("Cette famille n'accepte pas l'espèce : " + espece);
        }

        changerStatutAnimal(request.animalId(), "EN_ACCUEIL", "Placement en famille d'accueil");

        Placement placement = mapper.toEntity(request, famille);
        return placementRepository.save(placement);
    }

    public List<Placement> getPlacements(StatutPlacement statut, Long familleId, Long animalId) {
        if (statut != null) {
            return placementRepository.findByStatut(statut);
        }
        if (familleId != null) {
            return placementRepository.findByFamilleId(familleId);
        }
        if (animalId != null) {
            return placementRepository.findByAnimalId(animalId);
        }
        return placementRepository.findAll();
    }

    public Placement getPlacementById(Long id) {
        return placementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Placement introuvable avec l'id : " + id));
    }

    public Placement terminerPlacement(Long id, IssuePlacement issue) {
        Placement placement = getPlacementById(id);

        if (placement.getStatut() != StatutPlacement.EN_COURS) {
            throw new ConflictException("Seul un placement EN_COURS peut être terminé");
        }

        if (issue != IssuePlacement.ADOPTION) {
            changerStatutAnimal(placement.getAnimalId(), "DISPONIBLE", "Retour au refuge");
        }

        placement.setStatut(StatutPlacement.TERMINE);
        placement.setDateFinReelle(LocalDate.now());
        placement.setIssue(issue);
        return placementRepository.save(placement);
    }

    public Placement annulerPlacement(Long id) {
        Placement placement = getPlacementById(id);

        if (placement.getStatut() != StatutPlacement.EN_COURS) {
            throw new ConflictException("Seul un placement EN_COURS peut être annulé");
        }

        changerStatutAnimal(placement.getAnimalId(), "DISPONIBLE", "Placement annulé");

        placement.setStatut(StatutPlacement.ANNULE);
        placement.setDateFinReelle(LocalDate.now());
        placement.setIssue(IssuePlacement.ANNULATION);
        return placementRepository.save(placement);
    }

    private void changerStatutAnimal(Long animalId, String statut, String motif) {
        try {
            animalClient.changerStatut(animalId, Map.of(
                    "nouveauStatut", statut,
                    "motif", motif,
                    "origine", "MS3-Familles"
            ));
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Animal introuvable dans MS1 : " + animalId);
        } catch (FeignException.Conflict e) {
            throw new ConflictException("Transition de statut refusée par MS1 pour l'animal : " + animalId);
        } catch (FeignException e) {
            throw new ServiceIndisponibleException("MS1 n'a pas pu changer le statut de l'animal");
        }
    }
}