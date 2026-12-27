package com.awd.veterinaire.controller;

import com.awd.veterinaire.entity.Vaccination;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;

@RestController
@RequiredArgsConstructor
public class StatistiquesController {
    private final JdbcTemplate jdbc;
    private final Clock horloge;

    public record Bilan(long dossiers, long consultations, long traitementsEnCours,
                        long rappelsProches, long rappelsEnRetard) {}

    @GetMapping("/api/vet/statistics")
    @PreAuthorize("hasAnyRole('PERSONNEL','ADMIN')")
    @Operation(summary = "Bilan vétérinaire du refuge et rappels à sept jours")
    public Bilan bilan() {
        LocalDate jour = LocalDate.now(horloge);
        // Comme dans Vaccination.calculerStatut, le jour du rappel est inclus.
        return jdbc.queryForObject("""
                SELECT (SELECT COUNT(*) FROM dossier_medical),
                       (SELECT COUNT(*) FROM consultation),
                       (SELECT COUNT(*) FROM traitement WHERE statut = 'EN_COURS'),
                       (SELECT COUNT(*) FROM vaccination WHERE date_rappel BETWEEN ? AND ?),
                       (SELECT COUNT(*) FROM vaccination WHERE date_rappel < ?)
                """, (rs, n) -> new Bilan(rs.getLong(1), rs.getLong(2), rs.getLong(3),
                rs.getLong(4), rs.getLong(5)), jour, jour.plusDays(Vaccination.JOURS_AVANT_RAPPEL), jour);
    }
}
