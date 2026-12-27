package com.awd.animaux.controller;

import com.awd.animaux.entity.Animal;
import com.awd.animaux.entity.Espece;
import com.awd.animaux.entity.Sexe;
import com.awd.animaux.entity.StatutAnimal;
import com.awd.animaux.entity.Taille;
import com.awd.animaux.repository.AnimalRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Endpoints, codes HTTP et regles d'acces par role, sans Keycloak : le jeton est simule.
 * Chaque test est annule a la fin (@Transactional) : la base H2 reste vide entre deux tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AnimalApiTest {

    private static final String NOUVEL_ANIMAL = """
            {"nom":"Rex","espece":"CHIEN","race":"Berger","sexe":"MALE","dateNaissance":"2022-01-01",
             "taille":"GRAND","description":"Calme","niveauEnergie":3,"ententeEnfants":true,
             "ententeAutresAnimaux":false,"dateArrivee":"2026-12-01"}
            """;

    /** Les 8 premiers octets d'un vrai fichier PNG, suivis de quelques octets. */
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 13};

    @Autowired
    private MockMvc mvc;

    @Autowired
    private AnimalRepository repository;

    private static RequestPostProcessor role(String role) {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private Animal enregistrer(StatutAnimal statut) {
        Animal a = Animal.nouveau("Rex", Espece.CHIEN, Sexe.MALE, Taille.GRAND, LocalDate.of(2026, 1, 10));
        if (statut != StatutAnimal.DISPONIBLE) {
            a.changerStatut(statut, "PERSONNEL", null);
        }
        return repository.saveAndFlush(a);
    }

    // ---------- lecture publique ----------

    @Test
    void leCatalogueEstPublic() throws Exception {
        mvc.perform(get("/api/animaux"))
                .andExpect(status().isOk());
    }

    @Test
    void unAnimalAdopteNApparaitPasDansLeCataloguePublic() throws Exception {
        enregistrer(StatutAnimal.DISPONIBLE);
        enregistrer(StatutAnimal.ADOPTE);

        mvc.perform(get("/api/animaux"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void animalInconnuRenvoie404AvecLeFormatDErreurCommun() throws Exception {
        mvc.perform(get("/api/animaux/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.path").value("/api/animaux/999999"));
    }

    // ---------- creation et securite ----------

    @Test
    void creationSansJetonRenvoie401() throws Exception {
        mvc.perform(post("/api/animaux").contentType(MediaType.APPLICATION_JSON).content(NOUVEL_ANIMAL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creationParUnClientRenvoie403() throws Exception {
        mvc.perform(post("/api/animaux").with(role("CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(NOUVEL_ANIMAL))
                .andExpect(status().isForbidden());
    }

    @Test
    void creationParLePersonnelRenvoie201() throws Exception {
        mvc.perform(post("/api/animaux").with(role("PERSONNEL"))
                        .contentType(MediaType.APPLICATION_JSON).content(NOUVEL_ANIMAL))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.statut").value("DISPONIBLE"));
    }

    @Test
    void creationAvecDonneesInvalidesRenvoie400() throws Exception {
        mvc.perform(post("/api/animaux").with(role("PERSONNEL"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ---------- statut ----------

    @Test
    void changementDeStatutAutoriseRenvoie200() throws Exception {
        Long id = enregistrer(StatutAnimal.DISPONIBLE).getId();

        mvc.perform(patch("/api/animaux/" + id + "/statut").with(role("PERSONNEL"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nouveauStatut\":\"RESERVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("RESERVE"));
    }

    @Test
    void transitionInterditeRenvoie409() throws Exception {
        Long id = enregistrer(StatutAnimal.ADOPTE).getId();

        mvc.perform(patch("/api/animaux/" + id + "/statut").with(role("PERSONNEL"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"nouveauStatut\":\"DISPONIBLE\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    // ---------- photos par adresse web ----------

    @Test
    void uneSixiemePhotoRenvoie409() throws Exception {
        Animal a = Animal.nouveau("Rex", Espece.CHIEN, Sexe.MALE, Taille.GRAND, LocalDate.of(2026, 1, 10));
        for (int i = 1; i <= Animal.MAX_PHOTOS; i++) {
            a.ajouterPhoto("https://exemple.com/" + i + ".jpg", false);
        }
        Long id = repository.saveAndFlush(a).getId();

        mvc.perform(post("/api/animaux/" + id + "/photos").with(role("PERSONNEL"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"url\":\"https://exemple.com/6.jpg\",\"principale\":false}"))
                .andExpect(status().isConflict());
    }

    // ---------- photos envoyees depuis le PC ----------

    @Test
    void photoEnvoyeeDepuisLePcPuisAfficheeSansJeton() throws Exception {
        Long id = enregistrer(StatutAnimal.DISPONIBLE).getId();

        String reponse = mvc.perform(multipart("/api/animaux/" + id + "/photos/fichier")
                        .file(new MockMultipartFile("fichier", "rex.png", "image/png", PNG))
                        .with(role("PERSONNEL")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.principale").value(true))
                .andReturn().getResponse().getContentAsString();

        // L'image s'affiche sans jeton, comme dans une balise <img>
        String url = JsonPath.read(reponse, "$.url");
        mvc.perform(get(url))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/png"));
    }

    @Test
    void fichierQuiNEstPasUneImageRenvoie400() throws Exception {
        Long id = enregistrer(StatutAnimal.DISPONIBLE).getId();

        mvc.perform(multipart("/api/animaux/" + id + "/photos/fichier")
                        .file(new MockMultipartFile("fichier", "faux.png", "image/png", "pas une image".getBytes()))
                        .with(role("PERSONNEL")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void envoiDePhotoParUnClientRenvoie403() throws Exception {
        Long id = enregistrer(StatutAnimal.DISPONIBLE).getId();

        mvc.perform(multipart("/api/animaux/" + id + "/photos/fichier")
                        .file(new MockMultipartFile("fichier", "rex.png", "image/png", PNG))
                        .with(role("CLIENT")))
                .andExpect(status().isForbidden());
    }

    // ---------- reserve a ADMIN ----------

    @Test
    void suppressionParLePersonnelRenvoie403() throws Exception {
        Long id = enregistrer(StatutAnimal.DISPONIBLE).getId();

        mvc.perform(delete("/api/animaux/" + id).with(role("PERSONNEL")))
                .andExpect(status().isForbidden());
    }

    @Test
    void suppressionParLAdminRenvoie204() throws Exception {
        Long id = enregistrer(StatutAnimal.DISPONIBLE).getId();

        mvc.perform(delete("/api/animaux/" + id).with(role("ADMIN")))
                .andExpect(status().isNoContent());
    }

    @Test
    void statistiquesReserveesALAdmin() throws Exception {
        mvc.perform(get("/api/animaux/statistiques").with(role("PERSONNEL")))
                .andExpect(status().isForbidden());

        mvc.perform(get("/api/animaux/statistiques").with(role("ADMIN")))
                .andExpect(status().isOk());
    }
}