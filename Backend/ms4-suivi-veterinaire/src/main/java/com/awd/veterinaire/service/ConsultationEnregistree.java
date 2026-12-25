package com.awd.veterinaire.service;

import java.time.LocalDate;

public record ConsultationEnregistree(Long animalId, Long consultationId, LocalDate date) {
}
