package com.awd.veterinaire.service;

import java.time.LocalDate;
import com.fasterxml.jackson.annotation.JsonIgnore;

@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record RappelVaccination(Long animalId, String vaccin, LocalDate dateRappel, String responsableId,
                                @JsonIgnore Long vaccinationId) {
    public RappelVaccination(Long animalId, String vaccin, LocalDate dateRappel, String responsableId) {
        this(animalId, vaccin, dateRappel, responsableId, null);
    }
}
