package com.awd.visites.service;

import com.awd.visites.common.exception.BadRequestException;
import com.awd.visites.common.exception.ConflictException;
import com.awd.visites.common.exception.ResourceNotFoundException;
import com.awd.visites.dto.CreneauLotRequest;
import com.awd.visites.dto.CreneauRequest;
import com.awd.visites.dto.CreneauResponse;
import com.awd.visites.entity.Creneau;
import com.awd.visites.entity.StatutVisite;
import com.awd.visites.entity.Visite;
import com.awd.visites.event.EventPublisher;
import com.awd.visites.mapper.CreneauMapper;
import com.awd.visites.repository.CreneauRepository;
import com.awd.visites.repository.VisiteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import com.awd.visites.event.DonneesVisite;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CreneauService {

    private final CreneauRepository creneauRepository;
    private final VisiteRepository visiteRepository;
    private final CreneauMapper mapper;
    private final EventPublisher eventPublisher;

    @Transactional
    public CreneauResponse creer(CreneauRequest request) {
        verifierHeures(request.heureDebut(), request.heureFin());
        verifierPasDeChevauchement(request.date(), request.heureDebut(), request.heureFin(), null);
        return mapper.toResponse(creneauRepository.save(mapper.toEntity(request)));
    }

    @Transactional
    public List<CreneauResponse> creerEnLot(CreneauLotRequest request) {
        verifierHeures(request.heureDebut(), request.heureFin());
        int debutMin = request.heureDebut().toSecondOfDay() / 60;
        int finMin = request.heureFin().toSecondOfDay() / 60;
        int duree = request.dureeMinutes();

        List<Creneau> creneaux = new ArrayList<>();
        for (int m = debutMin; m + duree <= finMin; m += duree) {
            creneaux.add(Creneau.builder()
                    .date(request.date())
                    .heureDebut(LocalTime.of(m / 60, m % 60))
                    .heureFin(LocalTime.of((m + duree) / 60, (m + duree) % 60))
                    .capacite(request.capacite())
                    .placesRestantes(request.capacite())
                    .build());
        }
        if (creneaux.isEmpty()) {
            throw new BadRequestException("La durée est trop longue pour la plage horaire donnée");
        }
        for (Creneau c : creneaux) {
            verifierPasDeChevauchement(c.getDate(), c.getHeureDebut(), c.getHeureFin(), null);
        }
        return creneauRepository.saveAll(creneaux).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CreneauResponse> listerDisponibles(LocalDate date) {
        List<Creneau> creneaux = (date != null)
                ? creneauRepository.findByDateAndPlacesRestantesGreaterThanOrderByHeureDebut(date, 0)
                : creneauRepository.findByDateGreaterThanEqualAndPlacesRestantesGreaterThanOrderByDateAscHeureDebutAsc(LocalDate.now(), 0);
        return creneaux.stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CreneauResponse obtenir(Long id) {
        return mapper.toResponse(trouver(id));
    }

    @Transactional
    public CreneauResponse modifier(Long id, CreneauRequest request) {
        verifierHeures(request.heureDebut(), request.heureFin());
        Creneau creneau = trouver(id);

        boolean horaireModifie = !creneau.getDate().equals(request.date())
                || !creneau.getHeureDebut().equals(request.heureDebut())
                || !creneau.getHeureFin().equals(request.heureFin());

        int reservees = creneau.getCapacite() - creneau.getPlacesRestantes();
        if (horaireModifie) {
            verifierPasDeChevauchement(request.date(), request.heureDebut(), request.heureFin(), id);
            // Changer la date ou l'heure annule les visites déjà réservées sur ce créneau
            annulerVisites(id, "Créneau modifié");
            reservees = 0;
        } else if (request.capacite() < reservees) {
            throw new ConflictException("La capacité ne peut pas être inférieure aux places déjà réservées (" + reservees + ")");
        }
        creneau.setDate(request.date());
        creneau.setHeureDebut(request.heureDebut());
        creneau.setHeureFin(request.heureFin());
        creneau.setCapacite(request.capacite());
        creneau.setPlacesRestantes(request.capacite() - reservees);
        return mapper.toResponse(creneauRepository.save(creneau));
    }

    @Transactional
    public void supprimer(Long id) {
        Creneau creneau = trouver(id);
        annulerVisites(id, "Créneau supprimé");
        creneauRepository.delete(creneau);
    }

    private void annulerVisites(Long creneauId, String motif) {
        List<Visite> visites = visiteRepository.findByCreneauIdAndStatut(creneauId, StatutVisite.CONFIRMEE);
        for (Visite visite : visites) {
            visite.setStatut(StatutVisite.ANNULEE);
            visite.setMotifAnnulation(motif);
        }
        visiteRepository.saveAll(visites);

        // Événement asynchrone : VisiteAnnulée, une fois par visite annulée
        for (Visite visite : visites) {
            eventPublisher.publier("visite.annulee", "VisiteAnnulée", DonneesVisite.annulee(visite, motif));
        }
    }

    // Deux creneaux ne peuvent pas se chevaucher : sinon le meme horaire apparait en double.
    private void verifierPasDeChevauchement(LocalDate date, LocalTime debut, LocalTime fin, Long idIgnore) {
        boolean existe = (idIgnore == null)
                ? creneauRepository.existsByDateAndHeureDebutLessThanAndHeureFinGreaterThan(date, fin, debut)
                : creneauRepository.existsByDateAndHeureDebutLessThanAndHeureFinGreaterThanAndIdNot(date, fin, debut, idIgnore);
        if (existe) {
            throw new ConflictException("Un créneau existe déjà sur cette plage horaire (" + debut + " - " + fin + ")");
        }
    }

    private Creneau trouver(Long id) {
        return creneauRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ce créneau n'existe plus"));
    }

    private void verifierHeures(LocalTime debut, LocalTime fin) {
        if (!fin.isAfter(debut)) {
            throw new BadRequestException("L'heure de fin doit être après l'heure de début");
        }
    }
}