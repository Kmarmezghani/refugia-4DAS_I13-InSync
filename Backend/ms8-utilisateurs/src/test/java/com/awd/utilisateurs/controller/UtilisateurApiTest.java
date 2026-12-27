package com.awd.utilisateurs.controller;

import com.awd.utilisateurs.common.exception.KeycloakIndisponibleException;
import com.awd.utilisateurs.entity.TypeUtilisateur;
import com.awd.utilisateurs.entity.Utilisateur;
import com.awd.utilisateurs.repository.UtilisateurRepository;
import com.awd.utilisateurs.service.KeycloakService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import static org.mockito.Mockito.doThrow;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Endpoints, codes HTTP et regles d'acces, sans Keycloak :
 * le jeton est simule et KeycloakService est remplace par un mock.
 */
@SpringBootTest(properties = "notifications.service-key=01234567890123456789012345678901")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UtilisateurApiTest {
    @Test
    void adresseVeterinaireReserveeAuServiceEtSoumiseAuxPreferences() throws Exception {
        var utilisateur = enregistrer("vet", "vet@example.org");
        String url = "/internal/ms4/preference-email";
        mvc.perform(get(url).header("X-MS4-Account", "vet")).andExpect(status().isUnauthorized());
        var requete = get(url).header("X-MS4-Mail-Key", "01234567890123456789012345678901")
                .header("X-MS4-Account", "vet");
        mvc.perform(requete).andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().string("vet@example.org"));
        utilisateur.modifierPreferences(new com.awd.utilisateurs.entity.Preferences(false, false, false, "fr"));
        repository.flush();
        mvc.perform(requete).andExpect(status().isNoContent());
    }


    private static final String INSCRIPTION = """
            {"nom":"Ben Henia","prenom":"Youssef","email":"nouveau@esprit.tn","motDePasse":"Secret123!",
             "telephone":"+21612345678",
             "adresse":{"rue":"Rue 1","codePostal":"2000","ville":"Tunis","pays":"Tunisie"},
             "type":"%s"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UtilisateurRepository repository;

    @MockitoBean
    private KeycloakService keycloak;

    /** Jeton simule : sub = keycloakId, avec un role Keycloak. */
    private static RequestPostProcessor jeton(String sub, String role) {
        return jwt().jwt(j -> j.subject(sub)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private Utilisateur enregistrer(String keycloakId, String email) {
        return repository.saveAndFlush(Utilisateur.nouveau(keycloakId, "Ben Ali", "Ali", email,
                null, null, TypeUtilisateur.ADOPTANT, null));
    }

    // ---------- inscription publique ----------

    @Test
    void inscriptionSansJetonRenvoie201() throws Exception {
        when(keycloak.creerCompte(anyString(), anyString(), anyString(), anyString())).thenReturn("kc-nouveau");

        mvc.perform(post("/api/utilisateurs/inscription")
                        .contentType(MediaType.APPLICATION_JSON).content(INSCRIPTION.formatted("ADOPTANT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("nouveau@esprit.tn"))
                .andExpect(jsonPath("$.statut").value("ACTIF"));
    }

    @Test
    void inscriptionEnTantQuAdminRenvoie400() throws Exception {
        mvc.perform(post("/api/utilisateurs/inscription")
                        .contentType(MediaType.APPLICATION_JSON).content(INSCRIPTION.formatted("ADMIN")))
                .andExpect(status().isBadRequest());

        verify(keycloak, never()).creerCompte(anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void inscriptionAvecEmailExistantRenvoie409() throws Exception {
        enregistrer("kc-existant", "nouveau@esprit.tn");

        mvc.perform(post("/api/utilisateurs/inscription")
                        .contentType(MediaType.APPLICATION_JSON).content(INSCRIPTION.formatted("ADOPTANT")))
                .andExpect(status().isConflict());
    }

    @Test
    void keycloakIndisponibleRenvoie503() throws Exception {
        when(keycloak.creerCompte(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new KeycloakIndisponibleException("Keycloak indisponible", null));

        mvc.perform(post("/api/utilisateurs/inscription")
                        .contentType(MediaType.APPLICATION_JSON).content(INSCRIPTION.formatted("ADOPTANT")))
                .andExpect(status().isServiceUnavailable());
    }

    // ---------- securite ----------

    @Test
    void listeSansJetonRenvoie401() throws Exception {
        mvc.perform(get("/api/utilisateurs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listeReserveeAuPersonnel() throws Exception {
        mvc.perform(get("/api/utilisateurs").with(jeton("kc-client", "CLIENT")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/utilisateurs").with(jeton("kc-perso", "PERSONNEL")))
                .andExpect(status().isOk());
    }

    @Test
    void unClientVoitSonProfilMaisPasCeluiDUnAutre() throws Exception {
        Long moi = enregistrer("kc-moi", "moi@test.tn").getId();
        Long autre = enregistrer("kc-autre", "autre@test.tn").getId();

        mvc.perform(get("/api/utilisateurs/" + moi).with(jeton("kc-moi", "CLIENT")))
                .andExpect(status().isOk());

        mvc.perform(get("/api/utilisateurs/" + autre).with(jeton("kc-moi", "CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void administrationInterditeAuClientEtAuPersonnel() throws Exception {
        Long id = enregistrer("kc-ali", "ali@test.tn").getId();
        String suspension = "{\"nouveauStatut\":\"SUSPENDU\",\"motif\":\"Test\"}";

        mvc.perform(patch("/api/utilisateurs/" + id + "/statut").with(jeton("kc-client", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(suspension))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/utilisateurs/" + id + "/statut").with(jeton("kc-perso", "PERSONNEL"))
                        .contentType(MediaType.APPLICATION_JSON).content(suspension))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/utilisateurs/" + id + "/journal").with(jeton("kc-client", "CLIENT")))
                .andExpect(status().isForbidden());
    }

    // ---------- administration ----------

    @Test
    void lAdminSuspendUnCompteEtApparaitDansLeJournal() throws Exception {
        Long id = enregistrer("kc-ali", "ali@test.tn").getId();

        mvc.perform(patch("/api/utilisateurs/" + id + "/statut").with(jeton("admin-kc", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nouveauStatut\":\"SUSPENDU\",\"motif\":\"Comportement\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("SUSPENDU"));

        mvc.perform(get("/api/utilisateurs/" + id + "/journal").with(jeton("admin-kc", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].auteur").value("SYSTEME"))
                .andExpect(jsonPath("$[1].auteur").value("admin-kc"));
    }

    @Test
    void suspendreSansMotifRenvoie409() throws Exception {
        Long id = enregistrer("kc-ali", "ali@test.tn").getId();

        mvc.perform(patch("/api/utilisateurs/" + id + "/statut").with(jeton("admin-kc", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nouveauStatut\":\"SUSPENDU\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void utilisateurInconnuRenvoie404() throws Exception {
        mvc.perform(get("/api/utilisateurs/999999").with(jeton("kc-perso", "PERSONNEL")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
    @Test
    void modifierSonProfilMetAussiKeycloakAJour() throws Exception {
        Long id = enregistrer("kc-moi", "moi@test.tn").getId();

        mvc.perform(put("/api/utilisateurs/" + id).with(jeton("kc-moi", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Ben Henia\",\"prenom\":\"Youssef\",\"email\":\"moi@test.tn\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.prenom").value("Youssef"));

        verify(keycloak).mettreAJourCompte("kc-moi", "moi@test.tn", "Youssef", "Ben Henia");
    }

    @Test
    void siKeycloakEstIndisponibleLeProfilNEstPasModifie() throws Exception {
        Long id = enregistrer("kc-moi", "moi@test.tn").getId();
        doThrow(new KeycloakIndisponibleException("Keycloak indisponible", null))
                .when(keycloak).mettreAJourCompte(anyString(), anyString(), anyString(), anyString());

        mvc.perform(put("/api/utilisateurs/" + id).with(jeton("kc-moi", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Autre\",\"prenom\":\"Nom\",\"email\":\"moi@test.tn\"}"))
                .andExpect(status().isServiceUnavailable());
    }
}
