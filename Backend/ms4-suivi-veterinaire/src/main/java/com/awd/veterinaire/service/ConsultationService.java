package com.awd.veterinaire.service;

import com.awd.veterinaire.dto.ConsultationRequest;
import com.awd.veterinaire.dto.CorrectionConsultationRequest;
import com.awd.veterinaire.entity.Consultation;
import com.awd.veterinaire.dto.ConsultationResponse;
import com.awd.veterinaire.entity.DossierMedical;
import com.awd.veterinaire.mapper.ConsultationMapper;
import com.awd.veterinaire.repository.ConsultationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ConsultationService {

    private final ConsultationRepository repository;
    private final DossierMedicalService dossiers;
    private final ConsultationMapper mapper;
    private final ApplicationEventPublisher events;
    private final ResponsableSoin responsable;

    @Transactional
    public ConsultationResponse enregistrer(ConsultationRequest request) {
        DossierMedical dossier = dossiers.trouverDossier(request.dossierId());
        ConsultationResponse consultation = mapper.versResponse(repository.save(mapper.versEntite(request, dossier)));
        events.publishEvent(new ConsultationEnregistree(dossier.getAnimalId(), consultation.id(),
                consultation.dateConsultation(), responsable.courant()));
        return consultation;
    }

    @Transactional
    public ConsultationResponse corriger(Long id, CorrectionConsultationRequest request) {
        Consultation consultation = repository.verrouillerParId(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Soin introuvable."));
        consultation.corriger(request.dateConsultation(), request.motif(), request.diagnostic(),
                request.poids(), request.temperature(), request.remarques());
        return mapper.versResponse(consultation);
    }

    public ConsultationResponse lire(Long id) {
        return repository.findById(id)
                .map(mapper::versResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Consultation introuvable : " + id));
    }

    public List<ConsultationResponse> historique(Long dossierId) {
        dossiers.trouverDossier(dossierId);
        return repository.findAllByDossier_IdOrderByDateConsultationDescIdDesc(dossierId)
                .stream()
                .map(mapper::versResponse)
                .toList();
    }
}
