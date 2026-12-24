package com.awd.ms3_familles.service;

import com.awd.ms3_familles.common.exception.ConflictException;
import com.awd.ms3_familles.common.exception.ResourceNotFoundException;
import com.awd.ms3_familles.dto.FamilleRequest;
import com.awd.ms3_familles.entity.FamilleAccueil;
import com.awd.ms3_familles.entity.Placement;
import com.awd.ms3_familles.enums.StatutFamille;
import com.awd.ms3_familles.enums.StatutPlacement;
import com.awd.ms3_familles.mapper.FamilleMapper;
import com.awd.ms3_familles.repository.FamilleRepository;
import com.awd.ms3_familles.repository.PlacementRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class FamilleService {

    private final FamilleRepository repository;
    private final FamilleMapper mapper;
    private final PlacementRepository placementRepository;

    public FamilleService(FamilleRepository repository, FamilleMapper mapper,
                          PlacementRepository placementRepository) {
        this.repository = repository;
        this.mapper = mapper;
        this.placementRepository = placementRepository;
    }

    public FamilleAccueil creerFamille(FamilleRequest request) {
        if (repository.existsByEmail(request.email())) {
            throw new ConflictException("Cet email est déjà utilisé");
        }
        FamilleAccueil famille = mapper.toEntity(request);
        return repository.save(famille);
    }

    public List<FamilleAccueil> getFamilles(StatutFamille statut, String espece) {
        if (statut != null) {
            return repository.findByStatut(statut);
        }
        if (espece != null && !espece.isEmpty()) {
            return repository.findByEspece(espece);
        }
        return repository.findAll();
    }

    public FamilleAccueil getFamilleById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Famille introuvable avec l'id : " + id));
    }
    public FamilleAccueil changerStatut(Long id, StatutFamille statut) {
        FamilleAccueil famille = getFamilleById(id); // 404 if not found
        if (famille.getStatut() == statut) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT, "Statut déjà " + statut); // 409
        }
        famille.setStatut(statut);
        return repository.save(famille);
    }
    public FamilleAccueil modifierFamille(Long id, FamilleRequest request) {
        FamilleAccueil famille = getFamilleById(id); // 404

        if (repository.existsByEmailAndIdNot(request.email(), id)) {
            throw new ConflictException("Cet email est déjà utilisé");
        }

        long actifs = placementRepository.findByFamilleId(id).stream()
                .filter(p -> p.getStatut() == StatutPlacement.EN_COURS)
                .count();
        if (request.capacite() < actifs) {
            throw new ConflictException("Capacité inférieure au nombre d'animaux accueillis : " + actifs);
        }

        famille.setNom(request.nom());
        famille.setTelephone(request.telephone());
        famille.setEmail(request.email());
        famille.setAdresse(request.adresse());
        famille.setCapacite(request.capacite());
        famille.setEspecesAcceptees(request.especesAcceptees());
        return repository.save(famille);
    }

    public List<Placement> getPlacementsDeFamille(Long id) {
        getFamilleById(id); // 404 if the family doesn't exist
        return placementRepository.findByFamilleId(id);
    }
}