package com.awd.visites.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CreneauTest {

    private Creneau creneau(int capacite, int placesRestantes) {
        return Creneau.builder()
                .date(LocalDate.now().plusDays(3))
                .heureDebut(LocalTime.of(10, 0))
                .heureFin(LocalTime.of(10, 30))
                .capacite(capacite)
                .placesRestantes(placesRestantes)
                .build();
    }

    @Test
    void reserverPlace_retireUnePlace() {
        Creneau c = creneau(2, 2);
        c.reserverPlace();
        assertEquals(1, c.getPlacesRestantes());
    }

    @Test
    void reserverPlace_neDescendPasSousZero() {
        Creneau c = creneau(2, 0);
        c.reserverPlace();
        assertEquals(0, c.getPlacesRestantes());
    }

    @Test
    void libererPlace_rendUnePlace() {
        Creneau c = creneau(2, 1);
        c.libererPlace();
        assertEquals(2, c.getPlacesRestantes());
    }

    @Test
    void libererPlace_neDepassePasLaCapacite() {
        Creneau c = creneau(2, 2);
        c.libererPlace();
        assertEquals(2, c.getPlacesRestantes());
    }
}
