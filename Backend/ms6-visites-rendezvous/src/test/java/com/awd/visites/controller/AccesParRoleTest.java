package com.awd.visites.controller;

import com.awd.visites.client.AnimalClient;
import com.awd.visites.client.AnimalDto;
import com.awd.visites.entity.Creneau;
import com.awd.visites.entity.Evenement;
import com.awd.visites.entity.Inscription;
import com.awd.visites.entity.StatutEvenement;
import com.awd.visites.entity.StatutInscription;
import com.awd.visites.entity.StatutVisite;
import com.awd.visites.entity.TypeEvenement;
import com.awd.visites.entity.Visite;
import com.awd.visites.event.EventPublisher;
import com.awd.visites.repository.CreneauRepository;
import com.awd.visites.repository.EvenementRepository;
import com.awd.visites.repository.InscriptionRepository;
import com.awd.visites.repository.VisiteRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Verifie, pour CHAQUE endpoint de MS6 et pour chaque profil (sans jeton, CLIENT, PERSONNEL, ADMIN),
 * que l'acces est accorde ou refuse comme prevu :
 *  - sans jeton sur une route protegee : 401 ;
 *  - jeton valide mais role insuffisant : 403 (Forbidden) ;
 *  - role autorise : ni 401 ni 403 (le code metier, 200, 201, 404, 409... depend des donnees).
 * Chaque ligne du tableau donne le droit de chaque profil. Les corps JSON sont valides, car la
 * validation (400) passerait avant le controle du role.
 */
@SpringBootTest(classes = com.awd.visites.Ms6VisitesRendezvousApplication.class)
@AutoConfigureMockMvc
class AccesParRoleTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private CreneauRepository creneauRepository;
    @Autowired private VisiteRepository visiteRepository;
    @Autowired private EvenementRepository evenementRepository;
    @Autowired private InscriptionRepository inscriptionRepository;

    @MockitoBean private JwtDecoder jwtDecoder;
    @MockitoBean private AnimalClient animalClient;
    @MockitoBean private EventPublisher eventPublisher;

    private long creneauId;
    private long visiteId;
    private long evenementId;
    private long inscriptionId;

    /** Droits d'un endpoint : sans jeton, CLIENT, PERSONNEL, ADMIN (true = autorise). */
    private record Ligne(HttpMethod methode, String chemin, String corps,
                         boolean sansJeton, boolean client, boolean personnel, boolean admin) {
        boolean autorise(int profil) {
            return switch (profil) {
                case 0 -> sansJeton;
                case 1 -> client;
                case 2 -> personnel;
                default -> admin;
            };
        }
    }

    @BeforeEach
    void preparer() {
        when(animalClient.getAnimal(1L)).thenReturn(new AnimalDto(1L, "Rex", "CHIEN", "DISPONIBLE"));
        LocalDateTime debut = LocalDateTime.now().plusDays(5);
        Creneau c = creneauRepository.save(Creneau.builder()
                .date(debut.toLocalDate()).heureDebut(debut.toLocalTime().withNano(0))
                .heureFin(debut.toLocalTime().withNano(0).plusMinutes(30))
                .capacite(5).placesRestantes(5).build());
        creneauId = c.getId();
        // une visite et une inscription qui appartiennent a "user-1" (le CLIENT des tests)
        visiteId = visiteRepository.save(Visite.builder().visiteurId("user-1").animalId(1L).nomAnimal("Rex")
                .espece("CHIEN").creneauId(c.getId()).statut(StatutVisite.CONFIRMEE).build()).getId();
        Evenement e = evenementRepository.save(Evenement.builder().titre("Journee adoption")
                .type(TypeEvenement.JOURNEE_ADOPTION).date(LocalDateTime.now().plusDays(10)).lieu("Refuge")
                .capacite(20).placesRestantes(19).statut(StatutEvenement.PLANIFIE).build());
        evenementId = e.getId();
        inscriptionId = inscriptionRepository.save(Inscription.builder().evenementId(e.getId())
                .participantId("user-1").statut(StatutInscription.INSCRIT).build()).getId();
    }

    @AfterEach
    void nettoyer() {
        inscriptionRepository.deleteAll();
        visiteRepository.deleteAll();
        creneauRepository.deleteAll();
        evenementRepository.deleteAll();
    }

    private List<Ligne> endpoints() {
        String jour = LocalDate.now().plusDays(20).toString();
        String creneau = "{\"date\":\"" + jour + "\",\"heureDebut\":\"10:00:00\",\"heureFin\":\"11:00:00\",\"capacite\":2}";
        String lot = "{\"date\":\"" + jour + "\",\"heureDebut\":\"14:00:00\",\"heureFin\":\"15:00:00\","
                + "\"dureeMinutes\":30,\"capacite\":2}";
        String evenement = "{\"titre\":\"Atelier\",\"type\":\"ATELIER\",\"description\":\"d\",\"date\":\""
                + LocalDateTime.now().plusDays(30).withNano(0) + "\",\"lieu\":\"Refuge\",\"capacite\":5}";
        String visite = "{\"animalId\":1,\"creneauId\":" + creneauId + "}";
        HttpMethod G = HttpMethod.GET, P = HttpMethod.POST, U = HttpMethod.PUT, D = HttpMethod.DELETE, A = HttpMethod.PATCH;
        //                  methode chemin                                           corps      sans   client perso  admin
        return List.of(
                new Ligne(P, "/api/visites/creneaux", creneau,                        false, false, true,  true),
                new Ligne(P, "/api/visites/creneaux/lot", lot,                        false, false, true,  true),
                new Ligne(G, "/api/visites/creneaux", null,                           true,  true,  true,  true),
                new Ligne(G, "/api/visites/creneaux/" + creneauId, null,              false, true,  true,  true),
                new Ligne(U, "/api/visites/creneaux/" + creneauId, creneau,           false, false, true,  true),
                new Ligne(D, "/api/visites/creneaux/" + creneauId, null,              false, false, true,  true),
                new Ligne(P, "/api/visites", visite,                                  false, true,  false, false),
                new Ligne(G, "/api/visites", null,                                    false, true,  true,  true),
                new Ligne(D, "/api/visites/" + visiteId, null,                        false, true,  true,  true),
                new Ligne(A, "/api/visites/" + visiteId + "/effectuee", null,         false, false, true,  true),
                new Ligne(P, "/api/evenements", evenement,                            false, false, true,  true),
                new Ligne(G, "/api/evenements", null,                                 true,  true,  true,  true),
                new Ligne(P, "/api/evenements/" + evenementId + "/inscriptions", null, false, true,  false, false),
                new Ligne(G, "/api/evenements/mes-inscriptions", null,                false, true,  true,  true),
                new Ligne(G, "/api/evenements/" + evenementId + "/inscriptions", null, false, false, true,  true),
                new Ligne(D, "/api/evenements/" + evenementId + "/inscriptions/" + inscriptionId, null,
                                                                                      false, true,  true,  true),
                new Ligne(A, "/api/evenements/" + evenementId + "/annuler", null,     false, false, false, true));
    }

    private static RequestPostProcessor jeton(int profil) {
        return switch (profil) {
            case 1 -> jwt().jwt(j -> j.subject("user-1")).authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
            case 2 -> jwt().jwt(j -> j.subject("staff-1")).authorities(new SimpleGrantedAuthority("ROLE_PERSONNEL"));
            // ADMIN est un role composite qui contient PERSONNEL (comme dans Keycloak)
            default -> jwt().jwt(j -> j.subject("admin-1")).authorities(
                    new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("ROLE_PERSONNEL"));
        };
    }

    private void verifier(int profil, String nom) throws Exception {
        List<String> erreurs = new ArrayList<>();
        for (Ligne l : endpoints()) {
            MockHttpServletRequestBuilder req = request(l.methode(), l.chemin());
            if (l.corps() != null) req.contentType(MediaType.APPLICATION_JSON).content(l.corps());
            if (profil > 0) req.with(jeton(profil));
            int code = mockMvc.perform(req).andReturn().getResponse().getStatus();
            String attendu;
            boolean ok;
            if (l.autorise(profil)) {
                ok = code != 401 && code != 403;
                attendu = "ni 401 ni 403";
            } else if (profil == 0) {
                ok = code == 401;
                attendu = "401";
            } else {
                ok = code == 403;
                attendu = "403 (Forbidden)";
            }
            if (!ok) erreurs.add(nom + " : " + l.methode() + " " + l.chemin() + " -> " + code + ", attendu " + attendu);
        }
        assertTrue(erreurs.isEmpty(), "Droits incorrects :\n" + String.join("\n", erreurs));
    }

    @Test
    void sansJeton_401_surToutesLesRoutesProtegees() throws Exception {
        verifier(0, "sans jeton");
    }

    @Test
    void client_droitsDeChaqueEndpoint() throws Exception {
        verifier(1, "CLIENT");
    }

    @Test
    void personnel_droitsDeChaqueEndpoint() throws Exception {
        verifier(2, "PERSONNEL");
    }

    @Test
    void admin_droitsDeChaqueEndpoint() throws Exception {
        verifier(3, "ADMIN");
    }

    @Test
    void unClient_nePeutPasToucherLesDonneesDUnAutre_403() throws Exception {
        RequestPostProcessor autreClient = jwt().jwt(j -> j.subject("user-2"))
                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
        int annulerVisite = mockMvc.perform(request(HttpMethod.DELETE, "/api/visites/" + visiteId).with(autreClient))
                .andReturn().getResponse().getStatus();
        int seDesinscrire = mockMvc.perform(request(HttpMethod.DELETE,
                        "/api/evenements/" + evenementId + "/inscriptions/" + inscriptionId).with(autreClient))
                .andReturn().getResponse().getStatus();
        int voirLesVisitesDeUnAutre = mockMvc.perform(request(HttpMethod.GET, "/api/visites?visiteurId=user-1")
                        .with(autreClient)).andReturn().getResponse().getStatus();
        assertTrue(annulerVisite == 403 && seDesinscrire == 403 && voirLesVisitesDeUnAutre == 403,
                "attendu 403 partout, obtenu " + annulerVisite + ", " + seDesinscrire + ", " + voirLesVisitesDeUnAutre);
    }
}
