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
import com.awd.ms3_familles.messaging.EventPublisher;
import com.awd.ms3_familles.repository.FamilleRepository;
import com.awd.ms3_familles.repository.PlacementRepository;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.springframework.cloud.client.circuitbreaker.NoFallbackAvailableException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

@Service
public class PlacementService {

    private final PlacementRepository placementRepository;
    private final FamilleRepository familleRepository;
    private final AnimalClient animalClient;
    private final PlacementMapper mapper;
    private final EventPublisher publisher;
    private final UtilisateurVerificateur verificateur;

    public PlacementService(PlacementRepository placementRepository,
                            FamilleRepository familleRepository,
                            AnimalClient animalClient,
                            PlacementMapper mapper,
                            EventPublisher publisher,
                            UtilisateurVerificateur verificateur) {
        this.placementRepository = placementRepository;
        this.familleRepository = familleRepository;
        this.animalClient = animalClient;
        this.mapper = mapper;
        this.publisher = publisher;
        this.verificateur = verificateur;
    }

    public Placement creerPlacement(PlacementRequest request) {
        FamilleAccueil famille = familleRepository.findById(request.familleId())
                .orElseThrow(() -> new ResourceNotFoundException("Famille introuvable"));

        if (famille.getStatut() != StatutFamille.ACTIVE) {
            throw new ConflictException("La famille n'est pas active");
        }

        if (famille.getUtilisateurId() != null) { // old families have none
            verificateur.chargerActif(famille.getUtilisateurId());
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

        Map<String, Object> animal = appelerMs1(
                () -> animalClient.getAnimalById(request.animalId()), request.animalId());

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
        Placement saved = placementRepository.save(placement);
        publisher.placementCree(saved);
        return saved;
    }

    public List<Placement> getPlacements(StatutPlacement statut, Long familleId, Long animalId) {
        return placementRepository.findAll().stream()
                .filter(p -> statut == null || p.getStatut() == statut)
                .filter(p -> familleId == null
                        || (p.getFamille() != null && familleId.equals(p.getFamille().getId())))
                .filter(p -> animalId == null || animalId.equals(p.getAnimalId()))
                .toList();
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
        Placement saved = placementRepository.save(placement);
        publisher.placementTermine(saved);
        return saved;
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
        Placement saved = placementRepository.save(placement);
        publisher.placementTermine(saved);
        return saved;
    }

    private void changerStatutAnimal(Long animalId, String statut, String motif) {
        appelerMs1(() -> {
            animalClient.changerStatut(animalId, Map.of(
                    "nouveauStatut", statut,
                    "motif", motif,
                    "origine", "MS3-Familles"
            ));
            return null;
        }, animalId);
    }

    private <T> T appelerMs1(Supplier<T> appel, Long animalId) {
        try {
            return appel.get();
        } catch (NoFallbackAvailableException e) {
            Throwable cause = e.getCause();
            while (cause instanceof java.util.concurrent.CompletionException
                    || cause instanceof java.util.concurrent.ExecutionException) {
                cause = cause.getCause();
            }

            if (cause instanceof FeignException.NotFound) {
                throw new ResourceNotFoundException("Animal introuvable dans MS1 : " + animalId);
            }
            if (cause instanceof FeignException.Conflict) {
                throw new ConflictException("MS1 refuse le changement de statut : " + animalId);
            }
            if (cause instanceof CallNotPermittedException) {
                throw new ServiceIndisponibleException("MS1 indisponible (circuit ouvert)");
            }
            throw new ServiceIndisponibleException("MS1 indisponible");
        }
    }
}