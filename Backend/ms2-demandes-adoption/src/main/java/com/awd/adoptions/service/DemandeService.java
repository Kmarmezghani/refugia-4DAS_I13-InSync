package com.awd.adoptions.service;

import com.awd.adoptions.client.AnimalClient;
import com.awd.adoptions.client.AnimalDto;
import com.awd.adoptions.client.StatutAnimalRequest;
import com.awd.adoptions.common.exception.BadRequestException;
import com.awd.adoptions.common.exception.ConflictException;
import com.awd.adoptions.common.exception.ResourceNotFoundException;
import com.awd.adoptions.dto.DemandeRequest;
import com.awd.adoptions.dto.DemandeResponse;
import com.awd.adoptions.dto.StatutRequest;
import com.awd.adoptions.entity.DemandeAdoption;
import com.awd.adoptions.entity.StatutDemande;
import com.awd.adoptions.mapper.AdoptionMapper;
import com.awd.adoptions.repository.DemandeAdoptionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.awd.adoptions.entity.StatutDemande.*;

@Service
@RequiredArgsConstructor
@Transactional
public class DemandeService {
    private final EventPublisher eventPublisher;

    private static final Map<StatutDemande, Set<StatutDemande>> TRANSITIONS = Map.of(
            EN_ATTENTE, EnumSet.of(EN_ETUDE, ANNULEE),
            EN_ETUDE, EnumSet.of(ACCEPTEE, REFUSEE, ANNULEE),
            ACCEPTEE, EnumSet.of(FINALISEE, ANNULEE));

    private static final Set<StatutDemande> STATUTS_ACTIFS = EnumSet.of(EN_ATTENTE, EN_ETUDE, ACCEPTEE);

    private final DemandeAdoptionRepository repository;
    private final AdoptionMapper mapper;
    private final AnimalClient animalClient;

    private Map<String, Object> donnees(DemandeAdoption d) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("demandeId", d.getId());
        data.put("clientId", d.getClientId());
        data.put("clientEmail", d.getClientEmail());
        data.put("animalId", d.getAnimalId());
        data.put("animalNom", d.getAnimalNom());
        data.put("animalEspece", d.getAnimalEspece());
        return data;
    }

    public DemandeResponse creer(String clientId, String clientEmail, DemandeRequest request) {
        AnimalDto animal = animalClient.getAnimal(request.animalId());
        if (!"DISPONIBLE".equals(animal.statut())) {
            throw new ConflictException("L'animal n'est pas disponible (statut : " + animal.statut() + ")");
        }
        if (repository.existsByAnimalIdAndClientIdAndStatutIn(request.animalId(), clientId, STATUTS_ACTIFS)) {
            throw new ConflictException("Une demande active existe déjà pour cet animal");
        }
        DemandeAdoption demande = new DemandeAdoption();
        demande.setAnimalId(request.animalId());
        demande.setClientId(clientId);
        demande.setClientEmail(clientEmail);
        demande.setAnimalNom(animal.nom());
        demande.setAnimalEspece(animal.espece());
        demande = repository.save(demande);
        eventPublisher.publier("demande.creee", "DemandeAdoptionCréée", donnees(demande));
        return mapper.toResponse(demande);
    }

    @Transactional(readOnly = true)
    public List<DemandeResponse> lister() {
        return repository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DemandeResponse trouver(Long id) {
        return mapper.toResponse(chercher(id));
    }

    @Transactional(readOnly = true)
    public List<DemandeResponse> listerParClient(String clientId) {
        return repository.findByClientId(clientId).stream().map(mapper::toResponse).toList();
    }

    public DemandeResponse changerStatut(Long id, StatutRequest request) {
        DemandeAdoption demande = chercher(id);
        StatutDemande cible = request.statut();
        verifierTransition(demande, cible);

        if (cible == REFUSEE) {
            if (request.motifRefus() == null || request.motifRefus().isBlank()) {
                throw new BadRequestException("Le motif de refus est obligatoire");
            }
            demande.setMotifRefus(request.motifRefus());
        }
        if (cible == ACCEPTEE || cible == REFUSEE) {
            demande.setDateDecision(LocalDateTime.now());
        }
        if (cible == FINALISEE) {
            animalClient.changerStatut(demande.getAnimalId(),
                    new StatutAnimalRequest("ADOPTE", "Adoption finalisée (demande " + id + ")", "ms2-adoptions"));
        }
        // TODO S7 : publier l'événement correspondant
        demande.setStatut(cible);
        DemandeAdoption sauvee = repository.save(demande);
        publierStatut(sauvee, cible);
        return mapper.toResponse(sauvee);
    }

    public DemandeResponse annuler(Long id) {
        DemandeAdoption demande = chercher(id);
        verifierTransition(demande, ANNULEE);
        demande.setStatut(ANNULEE);
        return mapper.toResponse(repository.save(demande));
    }

    private void verifierTransition(DemandeAdoption demande, StatutDemande cible) {
        Set<StatutDemande> autorises = TRANSITIONS.getOrDefault(demande.getStatut(), Set.of());
        if (!autorises.contains(cible)) {
            throw new ConflictException("Transition interdite : " + demande.getStatut() + " -> " + cible);
        }
    }

    private DemandeAdoption chercher(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande introuvable : " + id));
    }

    private void publierStatut(DemandeAdoption d, StatutDemande cible) {
        Map<String, Object> data = donnees(d);
        switch (cible) {
            case ACCEPTEE -> eventPublisher.publier("demande.acceptee", "DemandeAdoptionAcceptée", data);
            case REFUSEE -> {
                data.put("motifRefus", d.getMotifRefus());
                eventPublisher.publier("demande.refusee", "DemandeAdoptionRefusée", data);
            }
            case FINALISEE -> eventPublisher.publier("adoption.finalisee", "AdoptionFinalisée", data);
            default -> { }
        }
    }
}