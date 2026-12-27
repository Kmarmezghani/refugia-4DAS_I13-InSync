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

    private FamilleAccueil compter(FamilleAccueil f) {
        f.setPlacesUtilisees((int) placementRepository
                .countByFamilleIdAndStatut(f.getId(), StatutPlacement.EN_COURS));
        return f;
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

    public List<FamilleAccueil> getFamilles(StatutFamille statut, String espece, boolean disponibles) {
        return repository.findAll().stream()
                .map(this::compter)
                .filter(f -> statut == null || f.getStatut() == statut)
                .filter(f -> espece == null || espece.isBlank()
                        || (f.getEspecesAcceptees() != null && f.getEspecesAcceptees().contains(espece)))
                .filter(f -> !disponibles
                        || (f.getStatut() == StatutFamille.ACTIVE && f.getPlacesLibres() > 0))
                .toList();
    }

    public FamilleAccueil getFamilleById(Long id) {
        return compter(repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Famille introuvable avec l'id : " + id)));
    }

    public FamilleAccueil getMaFamille(String keycloakId) {
        return compter(repository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new ResourceNotFoundException("Aucune famille pour ce compte")));
    }

    public FamilleAccueil changerStatut(Long id, StatutFamille statut) {
        FamilleAccueil famille = getFamilleById(id);
        if (famille.getStatut() == statut) {
            throw new ConflictException("Statut déjà " + statut);
        }
        famille.setStatut(statut);
        return compter(repository.save(famille));
    }

    public FamilleAccueil modifierFamille(Long id, FamilleRequest request) {
        FamilleAccueil famille = getFamilleById(id);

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

        long actifs = placementRepository.countByFamilleIdAndStatut(id, StatutPlacement.EN_COURS);
        if (request.capacite() < actifs) {
            throw new ConflictException("Capacité inférieure au nombre d'animaux accueillis : " + actifs);
        }

        mapper.copier(famille, request, u);
        return compter(repository.save(famille));
    }

    public List<Placement> getPlacementsDeFamille(Long id) {
        getFamilleById(id);
        return placementRepository.findByFamilleId(id);
    }
}