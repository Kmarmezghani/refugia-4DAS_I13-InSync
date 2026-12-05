package com.awd.dons.mapper;

import com.awd.dons.dto.ParrainageResponse;
import com.awd.dons.entity.Donateur;
import com.awd.dons.entity.Parrainage;

public final class ParrainageMapper {

    private ParrainageMapper() {
    }

    public static ParrainageResponse toResponse(Parrainage p, Donateur donateur) {
        return new ParrainageResponse(
                p.getId(),
                p.getDonateurId(),
                donateur != null ? donateur.getNom() : null,
                p.getAnimalId(),
                p.getMontantMensuel(),
                p.getDateDebut(),
                p.getDateFin(),
                p.getStatut());
    }
}