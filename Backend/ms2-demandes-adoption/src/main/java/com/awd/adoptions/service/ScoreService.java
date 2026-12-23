package com.awd.adoptions.service;

import com.awd.adoptions.client.AnimalClient;
import com.awd.adoptions.client.AnimalDto;
import com.awd.adoptions.common.exception.ResourceNotFoundException;
import com.awd.adoptions.dto.CompatibiliteResponse;
import com.awd.adoptions.dto.CritereScore;
import com.awd.adoptions.dto.ScoreResponse;
import com.awd.adoptions.entity.DemandeAdoption;
import com.awd.adoptions.entity.ProfilCandidat;
import com.awd.adoptions.entity.ScoreCompatibilite;
import com.awd.adoptions.repository.DemandeAdoptionRepository;
import com.awd.adoptions.repository.ProfilCandidatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ScoreService {

    private final DemandeAdoptionRepository demandeRepository;
    private final ProfilCandidatRepository profilRepository;
    private final AnimalClient animalClient;
    private final CompatibiliteCalculator calculator;

    /** Calcule et ENREGISTRE le score (200, 404, 503). */
    public ScoreResponse calculerScore(Long demandeId) {
        DemandeAdoption demande = chercherDemande(demandeId);
        List<CritereScore> criteres = evaluer(demande);

        ScoreCompatibilite score = demande.getScore() != null
                ? demande.getScore() : new ScoreCompatibilite();
        score.setScoreTotal(calculator.total(criteres));
        score.setDateCalcul(LocalDateTime.now());
        demande.setScore(score);
        demandeRepository.save(demande);

        return new ScoreResponse(demandeId, score.getScoreTotal(), score.getDateCalcul());
    }

    /** Renvoie le DÉTAIL du calcul, sans rien enregistrer (200, 404). */
    @Transactional(readOnly = true)
    public CompatibiliteResponse detail(Long demandeId) {
        DemandeAdoption demande = chercherDemande(demandeId);
        List<CritereScore> criteres = evaluer(demande);
        return new CompatibiliteResponse(demandeId, demande.getAnimalId(),
                calculator.total(criteres), criteres);
    }

    private List<CritereScore> evaluer(DemandeAdoption demande) {
        ProfilCandidat profil = profilRepository.findByClientId(demande.getClientId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Le client " + demande.getClientId() + " n'a pas de profil candidat"));
        AnimalDto animal = animalClient.getAnimal(demande.getAnimalId());
        return calculator.calculer(profil, animal);
    }

    private DemandeAdoption chercherDemande(Long id) {
        return demandeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Demande introuvable : " + id));
    }
}