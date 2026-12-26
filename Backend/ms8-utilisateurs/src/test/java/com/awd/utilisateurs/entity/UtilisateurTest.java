package com.awd.utilisateurs.entity;

import com.awd.utilisateurs.common.exception.ConflitMetierException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Regles metier de l'entite Utilisateur, sans base ni Spring. */
class UtilisateurTest {

    private Utilisateur nouveau(String keycloakId) {
        return Utilisateur.nouveau(keycloakId, "Ben Henia", "Youssef", "  Youssef@Esprit.TN ",
                "+21612345678", null, TypeUtilisateur.ADOPTANT, null);
    }

    @Test
    void unNouveauCompteEstActifAvecPreferencesParDefaut() {
        Utilisateur u = nouveau("kc-1");

        assertThat(u.getStatut()).isEqualTo(StatutCompte.ACTIF);
        assertThat(u.estActif()).isTrue();
        assertThat(u.getEmail()).isEqualTo("youssef@esprit.tn");
        assertThat(u.getPreferences().isNotificationsEmail()).isTrue();
        assertThat(u.getPreferences().getLangue()).isEqualTo("fr");
        assertThat(u.getJournal()).hasSize(1);
        assertThat(u.getJournal().get(0).getAction()).isEqualTo("CREATION");
        assertThat(u.getJournal().get(0).getAuteur()).isEqualTo("SYSTEME");
    }

    @Test
    void suspendreSansMotifEstRefuse() {
        Utilisateur u = nouveau("kc-1");

        assertThatThrownBy(() -> u.changerStatut(StatutCompte.SUSPENDU, null, "admin-kc"))
                .isInstanceOf(ConflitMetierException.class);
        assertThat(u.getStatut()).isEqualTo(StatutCompte.ACTIF);
    }

    @Test
    void suspendreAvecMotifEcritLeJournalAvecLAuteur() {
        Utilisateur u = nouveau("kc-1");

        ActionAdministration ligne = u.changerStatut(StatutCompte.SUSPENDU, "Comportement", "admin-kc");

        assertThat(u.getStatut()).isEqualTo(StatutCompte.SUSPENDU);
        assertThat(u.estActif()).isFalse();
        assertThat(u.getJournal()).hasSize(2);
        assertThat(ligne.getAuteur()).isEqualTo("admin-kc");
        assertThat(ligne.getMotif()).isEqualTo("Comportement");
    }

    @Test
    void reactiverNeDemandePasDeMotif() {
        Utilisateur u = nouveau("kc-1");
        u.changerStatut(StatutCompte.SUSPENDU, "Comportement", "admin-kc");

        u.changerStatut(StatutCompte.ACTIF, null, "admin-kc");

        assertThat(u.getStatut()).isEqualTo(StatutCompte.ACTIF);
    }

    @Test
    void unCompteDesactiveNePeutPlusRienFaire() {
        Utilisateur u = nouveau("kc-1");
        u.changerStatut(StatutCompte.DESACTIVE, "Demande de l'utilisateur", "admin-kc");

        assertThatThrownBy(() -> u.changerStatut(StatutCompte.ACTIF, null, "admin-kc"))
                .isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> u.modifierProfil("X", "Y", "x@y.tn", null, null))
                .isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> u.modifierPreferences(Preferences.parDefaut()))
                .isInstanceOf(ConflitMetierException.class);
        assertThatThrownBy(() -> u.changerType(TypeUtilisateur.DONATEUR, null, "admin-kc"))
                .isInstanceOf(ConflitMetierException.class);
    }

    @Test
    void changerVersLeMemeTypeEstRefuse() {
        Utilisateur u = nouveau("kc-1");

        assertThatThrownBy(() -> u.changerType(TypeUtilisateur.ADOPTANT, null, "admin-kc"))
                .isInstanceOf(ConflitMetierException.class);

        u.changerType(TypeUtilisateur.BENEVOLE, "Nouveau benevole", "admin-kc");
        assertThat(u.getType()).isEqualTo(TypeUtilisateur.BENEVOLE);
        assertThat(u.getJournal()).hasSize(2);
    }

    @Test
    void unProfilNeSeRelieAKeycloakQuUneFois() {
        Utilisateur u = nouveau(null);
        assertThat(u.getKeycloakId()).isNull();

        u.lierKeycloak("kc-42", "admin-kc");
        assertThat(u.getKeycloakId()).isEqualTo("kc-42");

        assertThatThrownBy(() -> u.lierKeycloak("kc-43", "admin-kc"))
                .isInstanceOf(ConflitMetierException.class);
    }
}