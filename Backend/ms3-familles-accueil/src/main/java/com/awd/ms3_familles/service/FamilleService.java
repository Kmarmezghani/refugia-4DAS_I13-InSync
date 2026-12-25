package com.awd.ms3_familles.service;

import com.awd.ms3_familles.common.exception.ConflictException;
import com.awd.ms3_familles.common.exception.ResourceNotFoundException;
import com.awd.ms3_familles.dto.FamilleRequest;
import com.awd.ms3_familles.dto.UtilisateurDto;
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
    private final UtilisateurVerificateur verificateur;

    public FamilleService(FamilleRepository repository,
                          FamilleMapper mapper,
                          PlacementRepository placementRepository,
                          UtilisateurVerificateur verificateur) {
        this.repository = repository;
        this.mapper = mapper;
        this.placementRepository = placementRepository;
        this.verificateur = verificateur;
    }

    public FamilleAccueil creerFamille(FamilleRequest request) {
        UtilisateurDto u = verificateur.chargerActif(request.utilisateurId());
        if (repository.existsByUtilisateurId(u.id()) || repository.existsByEmail(u.email())) {
            throw new ConflictException("Cet utilisateur a déjà une famille");
        }
        FamilleAccueil famille = new FamilleAccueil();
        mapper.copier(famille, request, u);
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
            throw new ConflictException("Statut déjà " + statut); // 409
        }
        famille.setStatut(statut);
        return repository.save(famille);
    }

    public FamilleAccueil modifierFamille(Long id, FamilleRequest request) {
        FamilleAccueil famille = getFamilleById(id); // 404

        if (famille.getUtilisateurId() != null
                && !famille.getUtilisateurId().equals(request.utilisateurId())) {
            throw new ConflictException("On ne peut pas changer l'utilisateur d'une famille");
        }
        UtilisateurDto u = verificateur.chargerActif(request.utilisateurId());
        if (famille.getUtilisateurId() == null && repository.existsByUtilisateurId(u.id())) {
            throw new ConflictException("Cet utilisateur a déjà une famille");
        }
        if (repository.existsByEmailAndIdNot(u.email(), id)) {
            throw new ConflictException("Cet email est déjà utilisé");
        }

        long actifs = placementRepository.findByFamilleId(id).stream()
                .filter(p -> p.getStatut() == StatutPlacement.EN_COURS)
                .count();
        if (request.capacite() < actifs) {
            throw new ConflictException("Capacité inférieure au nombre d'animaux accueillis : " + actifs);
        }

        mapper.copier(famille, request, u);
        return repository.save(famille);
    }

    public List<Placement> getPlacementsDeFamille(Long id) {
        getFamilleById(id); // 404 if the family doesn't exist
        return placementRepository.findByFamilleId(id);
    }
    public FamilleAccueil getMaFamille(String keycloakId) {
        return repository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResourceNotFoundException("Aucune famille pour ce compte"));
    }
}