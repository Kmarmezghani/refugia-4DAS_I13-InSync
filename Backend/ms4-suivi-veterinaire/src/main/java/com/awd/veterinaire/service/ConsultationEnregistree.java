package com.awd.veterinaire.service;

import java.time.LocalDate;

@com.fasterxml.jackson.annotation.JsonInclude(com.fasterxml.jackson.annotation.JsonInclude.Include.NON_NULL)
public record ConsultationEnregistree(Long animalId, Long consultationId, LocalDate date, String responsableId) {
}
