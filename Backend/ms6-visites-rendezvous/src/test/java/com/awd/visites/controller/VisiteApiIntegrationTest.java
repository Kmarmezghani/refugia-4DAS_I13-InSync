package com.awd.visites.controller;

import com.awd.visites.client.AnimalClient;
import com.awd.visites.client.AnimalDto;
import com.awd.visites.entity.Creneau;
import com.awd.visites.entity.Evenement;
import com.awd.visites.entity.StatutEvenement;
import com.awd.visites.entity.TypeEvenement;
import com.awd.visites.entity.StatutVisite;
import com.awd.visites.entity.Visite;
import com.awd.visites.event.EventPublisher;
import com.awd.visites.repository.CreneauRepository;
import com.awd.visites.repository.EvenementRepository;
import com.awd.visites.repository.VisiteRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Test d'integration : vraie base H2, vraie securite (roles et identifiant du token),
 * MS1, RabbitMQ et Keycloak sont simules.
 */
@SpringBootTest(classes = com.awd.visites.Ms6VisitesRendezvousApplication.class)
@AutoConfigureMockMvc
class VisiteApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CreneauRepository creneauRepository;
    @Autowired private VisiteRepository visiteRepository;
    @Autowired private EvenementRepository evenementRepository;

    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private AnimalClient animalClient;
    @MockitoBean private EventPublisher eventPublisher;

    @BeforeEach
    void preparer() {
        when(animalClient.getAnimal(1L)).thenReturn(new AnimalDto(1L, "Rex", "CHIEN", "DISPONIBLE"));
        when(animalClient.getAnimal(2L)).thenReturn(new AnimalDto(2L, "Luna", "CHAT", "ADOPTE"));
    }

    @AfterEach
    void nettoyer() {
        visiteRepository.deleteAll();
        creneauRepository.deleteAll();
        evenementRepository.deleteAll();
    }

    // ---------- outils ----------

    /** Un utilisateur connecte avec le role CLIENT ; 'id' joue le role du keycloakId (sub du token). */
    private static RequestPostProcessor client(String id) {
        return jwt().jwt(j -> j.subject(id)).authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    private static RequestPostProcessor personnel() {
        return jwt().jwt(j -> j.subject("staff-1")).authorities(new SimpleGrantedAuthority("ROLE_PERSONNEL"));
    }

    /** Un administrateur : dans Keycloak, ADMIN est un role composite qui contient PERSONNEL. */
    private static RequestPostProcessor admin() {
        return jwt().jwt(j -> j.subject("admin-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_PERSONNEL"));
    }

    private Evenement evenement() {
        return evenementRepository.save(Evenement.builder()
                .titre("Journee adoption")
                .type(TypeEvenement.JOURNEE_ADOPTION)
                .date(LocalDateTime.now().plusDays(10))
                .lieu("Refuge")
                .capacite(20)
                .placesRestantes(20)
                .statut(StatutEvenement.PLANIFIE)
                .build());
    }

    private Creneau creneau(LocalDateTime debut) {
        return creneauRepository.save(Creneau.builder()
                .date(debut.toLocalDate())
                .heureDebut(debut.toLocalTime().withNano(0))
                .heureFin(debut.toLocalTime().withNano(0).plusMinutes(30))
                .capacite(2)
                .placesRestantes(2)
                .build());
    }

    private Visite visite(String visiteurId, Creneau creneau) {
        return visiteRepository.save(Visite.builder()
                .visiteurId(visiteurId)
                .animalId(1L)
                .nomAnimal("Rex")
                .espece("CHIEN")
                .creneauId(creneau.getId())
                .statut(StatutVisite.CONFIRMEE)
                .build());
    }

    // Pas de visiteurId dans le corps : le visiteur est le compte connecte (jeton).
    private String jsonVisite(long animalId, long creneauId) {
        return """
                {"animalId": %d, "creneauId": %d}
                """.formatted(animalId, creneauId);
    }

    // ---------- acces public et securite ----------

    @Test
    void listerLesCreneaux_estPublic() throws Exception {
        mockMvc.perform(get("/api/visites/creneaux"))
                .andExpect(status().isOk());
    }

    @Test
    void lireUnCreneau_connecte_200() throws Exception {
        Creneau c = creneau(LocalDateTime.now().plusDays(3));

        mockMvc.perform(get("/api/visites/creneaux/" + c.getId()).with(client("user-1")))
                .andExpect(status().isOk());
    }

    @Test
    void lireUnCreneau_inexistant_404() throws Exception {
        mockMvc.perform(get("/api/visites/creneaux/999999").with(client("user-1")))
                .andExpect(status().isNotFound());
    }

    @Test
    void reserverUneVisite_sansToken_401() throws Exception {
        Creneau c = creneau(LocalDateTime.now().plusDays(3));

        mockMvc.perform(post("/api/visites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonVisite(1, c.getId())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void creerUnCreneau_parUnClient_403() throws Exception {
        mockMvc.perform(post("/api/visites/creneaux")
                        .with(client("user-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "%s", "heureDebut": "10:00:00", "heureFin": "10:30:00", "capacite": 2}
                                """.formatted(LocalDate.now().plusDays(5))))
                .andExpect(status().isForbidden());
    }

    @Test
    void creerUnCreneau_parLePersonnel_201() throws Exception {
        mockMvc.perform(post("/api/visites/creneaux")
                        .with(personnel())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "%s", "heureDebut": "10:00:00", "heureFin": "10:30:00", "capacite": 2}
                                """.formatted(LocalDate.now().plusDays(5))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.placesRestantes").value(2));
    }

    @Test
    void creerUnCreneau_surUneHeureDejaPrise_409() throws Exception {
        String json = """
                {"date": "%s", "heureDebut": "10:00:00", "heureFin": "10:30:00", "capacite": 2}
                """.formatted(LocalDate.now().plusDays(6));

        mockMvc.perform(post("/api/visites/creneaux").with(personnel())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/visites/creneaux").with(personnel())
                        .contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict());
    }

    @Test
    void sInscrireAUnEvenement_parLePersonnel_403() throws Exception {
        mockMvc.perform(post("/api/evenements/1/inscriptions").with(personnel())
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden());
    }

    @Test
    void sInscrireAUnEvenement_leParticipantVientDuJeton_pasDuCorps() throws Exception {
        Evenement e = evenement();
        // Meme si le corps contient un autre participantId, il est ignore : c'est le compte connecte qui s'inscrit.
        mockMvc.perform(post("/api/evenements/" + e.getId() + "/inscriptions").with(client("user-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"participantId\": \"user-2\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.participantId").value("user-1"));
    }

    @Test
    void sInscrireAUnEvenement_sansJeton_401() throws Exception {
        mockMvc.perform(post("/api/evenements/1/inscriptions"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- annulation d'un evenement : ADMIN seulement ----------

    @Test
    void annulerUnEvenement_admin_200() throws Exception {
        Evenement e = evenement();
        mockMvc.perform(patch("/api/evenements/" + e.getId() + "/annuler").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ANNULE"));
    }

    @Test
    void annulerUnEvenement_personnel_403() throws Exception {
        Evenement e = evenement();
        mockMvc.perform(patch("/api/evenements/" + e.getId() + "/annuler").with(personnel()))
                .andExpect(status().isForbidden());
    }

    @Test
    void annulerUnEvenement_client_403() throws Exception {
        Evenement e = evenement();
        mockMvc.perform(patch("/api/evenements/" + e.getId() + "/annuler").with(client("user-1")))
                .andExpect(status().isForbidden());
    }

    @Test
    void annulerUnEvenement_sansToken_401() throws Exception {
        mockMvc.perform(patch("/api/evenements/1/annuler"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mesInscriptions_connecte_200() throws Exception {
        mockMvc.perform(get("/api/evenements/mes-inscriptions").with(client("user-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void mesInscriptions_sansToken_401() throws Exception {
        mockMvc.perform(get("/api/evenements/mes-inscriptions"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- reservation d'une visite ----------

    @Test
    void reserverUneVisite_pourSoiMeme_201_avecLesDonneesDeMS1() throws Exception {
        Creneau c = creneau(LocalDateTime.now().plusDays(3));

        mockMvc.perform(post("/api/visites")
                        .with(client("user-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonVisite(1, c.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.visiteurId").value("user-1"))
                .andExpect(jsonPath("$.statut").value("CONFIRMEE"))
                .andExpect(jsonPath("$.nomAnimal").value("Rex"))
                .andExpect(jsonPath("$.espece").value("CHIEN"));
    }

    @Test
    void reserverUneVisite_visiteurIdDuCorpsIgnore_leJetonFaitFoi_201() throws Exception {
        Creneau c = creneau(LocalDateTime.now().plusDays(3));

        mockMvc.perform(post("/api/visites")
                        .with(client("user-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"visiteurId": "user-2", "animalId": 1, "creneauId": %d}
                                """.formatted(c.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.visiteurId").value("user-1"));
    }

    @Test
    void reserverUneVisite_parLePersonnel_403() throws Exception {
        Creneau c = creneau(LocalDateTime.now().plusDays(3));

        mockMvc.perform(post("/api/visites")
                        .with(personnel())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonVisite(1, c.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void reserverUneVisite_animalNonDisponible_409() throws Exception {
        Creneau c = creneau(LocalDateTime.now().plusDays(3));

        mockMvc.perform(post("/api/visites")
                        .with(client("user-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonVisite(2, c.getId())))
                .andExpect(status().isConflict());
    }

    @Test
    void reserverUneVisite_creneauInexistant_404() throws Exception {
        mockMvc.perform(post("/api/visites")
                        .with(client("user-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonVisite(1, 999999)))
                .andExpect(status().isNotFound());
    }

    // ---------- consultation ----------

    @Test
    void listerSesVisites_ok_maisPasCellesDUnAutre() throws Exception {
        Creneau c = creneau(LocalDateTime.now().plusDays(3));
        visite("user-1", c);

        mockMvc.perform(get("/api/visites").param("visiteurId", "user-1").with(client("user-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].visiteurId").value("user-1"));

        mockMvc.perform(get("/api/visites").param("visiteurId", "user-1").with(client("user-2")))
                .andExpect(status().isForbidden());
    }

    @Test
    void listerLesVisites_client_sansParametre_neVoitQueLesSiennes() throws Exception {
        Creneau c = creneau(LocalDateTime.now().plusDays(3));
        visite("user-1", c);
        visite("user-2", c);

        mockMvc.perform(get("/api/visites").with(client("user-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].visiteurId").value("user-1"));
    }

    // ---------- annulation et regle des 24 h ----------

    @Test
    void annulerUneVisite_clientMoinsDe24h_409() throws Exception {
        Visite v = visite("user-1", creneau(LocalDateTime.now().plusHours(5)));

        mockMvc.perform(delete("/api/visites/" + v.getId()).with(client("user-1")))
                .andExpect(status().isConflict());
    }

    @Test
    void annulerUneVisite_personnelMoinsDe24h_204() throws Exception {
        Visite v = visite("user-1", creneau(LocalDateTime.now().plusHours(5)));

        mockMvc.perform(delete("/api/visites/" + v.getId()).with(personnel()))
                .andExpect(status().isNoContent());
    }

    @Test
    void annulerUneVisite_clientPlusDe24h_204() throws Exception {
        Visite v = visite("user-1", creneau(LocalDateTime.now().plusDays(3)));

        mockMvc.perform(delete("/api/visites/" + v.getId()).with(client("user-1")))
                .andExpect(status().isNoContent());
    }

    @Test
    void annulerLaVisiteDUnAutre_403() throws Exception {
        Visite v = visite("user-1", creneau(LocalDateTime.now().plusDays(3)));

        mockMvc.perform(delete("/api/visites/" + v.getId()).with(client("user-2")))
                .andExpect(status().isForbidden());
    }

    // ---------- marquer effectuee (reserve au personnel) ----------

    @Test
    void marquerEffectuee_client_403_personnel_200() throws Exception {
        Visite v = visite("user-1", creneau(LocalDateTime.now().plusDays(3)));

        mockMvc.perform(patch("/api/visites/" + v.getId() + "/effectuee").with(client("user-1")))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/visites/" + v.getId() + "/effectuee").with(personnel()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("EFFECTUEE"));
    }
}
