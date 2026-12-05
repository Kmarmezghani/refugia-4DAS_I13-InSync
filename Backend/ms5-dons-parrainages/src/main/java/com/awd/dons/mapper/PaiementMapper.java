package com.awd.dons.mapper;

import com.awd.dons.dto.PaiementResponse;
import com.awd.dons.dto.RecuResponse;
import com.awd.dons.entity.Donateur;
import com.awd.dons.entity.Paiement;
import com.awd.dons.entity.Recu;

public final class PaiementMapper {

    private PaiementMapper() {
    }

    public static PaiementResponse toResponse(Paiement p, Recu recu) {
        return new PaiementResponse(
                p.getId(),
                p.getDonId(),
                p.getParrainageId(),
                p.getMontant(),
                p.getDatePaiement(),
                p.getModePaiement(),
                p.getStatut(),
                recu != null ? recu.getNumero() : null);
    }

    public static RecuResponse toRecuResponse(Paiement p, Donateur donateur) {
        Recu r = p.getRecu();
        return new RecuResponse(
                r.getNumero(),
                r.getDateEmission(),
                r.getMontant(),
                p.getId(),
                donateur != null ? donateur.getNom() : null,
                donateur != null ? donateur.getEmail() : null);
    }
}