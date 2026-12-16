package com.awd.utilisateurs.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Cycle de vie d'un compte :
 * ACTIF ⇄ SUSPENDU, et ACTIF ou SUSPENDU → DESACTIVE (état final).
 */
public enum StatutCompte {
    ACTIF,
    SUSPENDU,
    DESACTIVE;

    public Set<StatutCompte> suivantsAutorises() {
        return switch (this) {
            case ACTIF -> EnumSet.of(SUSPENDU, DESACTIVE);
            case SUSPENDU -> EnumSet.of(ACTIF, DESACTIVE);
            case DESACTIVE -> EnumSet.noneOf(StatutCompte.class);
        };
    }

    public boolean peutPasserA(StatutCompte cible) {
        return suivantsAutorises().contains(cible);
    }
}