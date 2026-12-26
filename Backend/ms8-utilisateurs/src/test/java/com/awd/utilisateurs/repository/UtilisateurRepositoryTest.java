package com.awd.utilisateurs.repository;

import com.awd.utilisateurs.entity.StatutCompte;
import com.awd.utilisateurs.entity.TypeUtilisateur;
import com.awd.utilisateurs.entity.Utilisateur;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Mapping JPA (Adresse, Preferences, journal), recherches et contraintes d'unicite sur H2. */
@DataJpaTest
@ActiveProfiles("test")
class UtilisateurRepositoryTest {

    @Autowired
    private UtilisateurRepository repository;

    @Autowired
    private ActionAdministrationRepository actions;

    private Utilisateur ali;

    @BeforeEach
    void donnees() {
        ali = repository.saveAndFlush(Utilisateur.nouveau("kc-ali", "Ben Ali", "Ali", "ali@test.tn",
                null, null, TypeUtilisateur.ADOPTANT, null));

        Utilisateur sara = Utilisateur.nouveau("kc-sara", "Trabelsi", "Sara", "sara@test.tn",
                null, null, TypeUtilisateur.DONATEUR, null);
        sara.changerStatut(StatutCompte.SUSPENDU, "Test", "admin-kc");
        repository.saveAndFlush(sara);
    }

    @Test
    void rechercheParEmailEtKeycloakId() {
        assertThat(repository.existsByEmail("ali@test.tn")).isTrue();
        assertThat(repository.existsByEmail("inconnu@test.tn")).isFalse();
        assertThat(repository.existsByKeycloakId("kc-sara")).isTrue();
        assertThat(repository.findByKeycloakId("kc-ali")).get()
                .extracting(Utilisateur::getPrenom).isEqualTo("Ali");
    }

    @Test
    void filtreParTypeEtStatut() {
        PageRequest page = PageRequest.of(0, 10);

        assertThat(repository.findByType(TypeUtilisateur.ADOPTANT, page).getTotalElements()).isEqualTo(1);
        assertThat(repository.findByStatut(StatutCompte.SUSPENDU, page).getTotalElements()).isEqualTo(1);
        assertThat(repository.findByTypeAndStatut(TypeUtilisateur.DONATEUR, StatutCompte.ACTIF, page)
                .getTotalElements()).isZero();
    }

    @Test
    void leJournalEstEnregistreAvecLUtilisateur() {
        assertThat(actions.findByUtilisateurIdOrderByDateActionAscIdAsc(ali.getId()))
                .extracting(a -> a.getAction())
                .containsExactly("CREATION");
    }

    @Test
    void emailEnDoubleRefuseParLaBase() {
        Utilisateur doublon = Utilisateur.nouveau("kc-autre", "X", "Y", "ali@test.tn",
                null, null, TypeUtilisateur.ADOPTANT, null);

        assertThatThrownBy(() -> repository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void keycloakIdEnDoubleRefuseParLaBase() {
        Utilisateur doublon = Utilisateur.nouveau("kc-ali", "X", "Y", "autre@test.tn",
                null, null, TypeUtilisateur.ADOPTANT, null);

        assertThatThrownBy(() -> repository.saveAndFlush(doublon))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}