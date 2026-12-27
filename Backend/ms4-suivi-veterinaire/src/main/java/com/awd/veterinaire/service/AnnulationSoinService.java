package com.awd.veterinaire.service;

import com.awd.veterinaire.dto.AnnulationSoinResponse;
import com.awd.veterinaire.repository.ConsultationRepository;
import com.awd.veterinaire.repository.TraitementRepository;
import com.awd.veterinaire.repository.VaccinationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AnnulationSoinService {
    private final ConsultationRepository consultations;
    private final VaccinationRepository vaccinations;
    private final TraitementRepository traitements;
    private final DossierMedicalService dossiers;
    private final JdbcTemplate jdbc;

    @Transactional(readOnly = true)
    public List<AnnulationSoinResponse> historique(long dossierId) {
        dossiers.trouverDossier(dossierId);
        // Les soins annulés sont masqués par JPA. Le journal lit les entrées conservées.
        return jdbc.query("""
                SELECT a.type_soin, a.soin_id, c.motif AS libelle, a.motif, a.auteur, a.annule_le
                FROM consultation c JOIN annulation_soin a ON a.soin_id = c.id AND a.type_soin = 'consultations'
                WHERE c.dossier_id = ?
                UNION ALL
                SELECT a.type_soin, a.soin_id, v.vaccin, a.motif, a.auteur, a.annule_le
                FROM vaccination v JOIN annulation_soin a ON a.soin_id = v.id AND a.type_soin = 'vaccinations'
                WHERE v.dossier_id = ?
                UNION ALL
                SELECT a.type_soin, a.soin_id, t.medicament, a.motif, a.auteur, a.annule_le
                FROM traitement t JOIN annulation_soin a ON a.soin_id = t.id AND a.type_soin = 'treatments'
                WHERE t.dossier_id = ?
                ORDER BY annule_le DESC, type_soin, soin_id DESC
                """, (rs, i) -> new AnnulationSoinResponse(rs.getString("type_soin"), rs.getLong("soin_id"),
                rs.getString("libelle"), rs.getString("motif"), rs.getString("auteur"),
                rs.getTimestamp("annule_le").toInstant()), dossierId, dossierId, dossierId);
    }

    @Transactional
    public void annuler(String type, long id, String auteur, String motif) {
        // Même verrou que les corrections et le planificateur de rappels.
        var soin = switch (type) {
            case "consultations" -> consultations.verrouillerParId(id);
            case "vaccinations" -> vaccinations.verrouillerParId(id);
            case "treatments" -> traitements.verrouillerParId(id);
            default -> throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Type de soin introuvable.");
        };
        if (soin.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Soin introuvable.");
        }
        jdbc.update("insert into annulation_soin (type_soin, soin_id, auteur, motif) values (?, ?, ?, ?)",
                type, id, auteur, motif.strip());
        if ("vaccinations".equals(type)) {
            jdbc.update("""
                    delete from evenement_veterinaire where id in (
                        select evenement_id from rappel_en_attente where vaccination_id = ?
                    )
                    """, id);
        }
    }
}
