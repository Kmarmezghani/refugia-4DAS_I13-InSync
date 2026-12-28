package com.awd.visites.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "creneau")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Creneau {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate date;

    @Column(nullable = false)
    private LocalTime heureDebut;

    @Column(nullable = false)
    private LocalTime heureFin;

    @Column(nullable = false)
    private int capacite;

    @Column(nullable = false)
    private int placesRestantes;

    // Verrou optimiste : si deux requetes modifient les places en meme temps, la seconde echoue (409).
    @Version
    @Column(nullable = false, columnDefinition = "bigint default 0")
    private long version;

    public void reserverPlace() {
        if (placesRestantes > 0) {
            placesRestantes--;
        }
    }

    public void libererPlace() {
        if (placesRestantes < capacite) {
            placesRestantes++;
        }
    }
}
