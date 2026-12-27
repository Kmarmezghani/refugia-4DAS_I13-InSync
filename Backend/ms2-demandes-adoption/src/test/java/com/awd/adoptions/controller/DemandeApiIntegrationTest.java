package com.awd.adoptions.controller;

import com.awd.adoptions.AdoptionsApplication;
import com.awd.adoptions.client.AnimalClient;
import com.awd.adoptions.client.AnimalDto;
import com.awd.adoptions.common.exception.ServiceUnavailableException;
import com.awd.adoptions.entity.DemandeAdoption;
import com.awd.adoptions.entity.StatutDemande;
import com.awd.adoptions.repository.DemandeAdoptionRepository;
import com.awd.adoptions.service.EventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests d'integration : vraie base H2, vraie securite ; MS1 et RabbitMQ sont simules. */
@SpringBootTest(classes = AdoptionsApplication.class)
@AutoConfigureMockMvc
class DemandeApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private DemandeAdoptionRepository repository;

    @MockitoBean
    private AnimalClient animalClient;

    @MockitoBean
    private EventPublisher eventPublisher;

    @BeforeEach
    void viderLaBase() {
        repository.deleteAll();
    }

    // ---------- Creation ----------

    @Test
    void creer_renvoie201_etPublieEvenementAvecEmail() throws Exception {
        animalAvecStatut("DISPONIBLE");

        creerDemande().andExpect(status().isCreated())
                .andExpect(jsonPath("$.clientId").value("client-a"))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));

        verify(eventPublisher).publier(eq("demande.creee"), anyString(),
                argThat(data -> data.toString().contains("clientEmail=client-a@test.com")));
    }

    @Test
    void creer_animalNonDisponible_renvoie409() throws Exception {
        animalAvecStatut("ADOPTE");

        creerDemande().andExpect(status().isConflict());
    }

    @Test
    void creer_deuxFoisLeMemeAnimal_renvoie409() throws Exception {
        animalAvecStatut("DISPONIBLE");

        creerDemande().andExpect(status().isCreated());
        creerDemande().andExpect(status().isConflict());
    }

    // ---------- Securite ----------

    @Test
    void sansJeton_renvoie401() throws Exception {
        mvc.perform(get("/api/demandes")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientQuiListeTout_renvoie403() throws Exception {
        mvc.perform(get("/api/demandes").with(client("client-a"))).andExpect(status().isForbidden());
    }

    @Test
    void chacunNeVoitQueSaDemande() throws Exception {
        Long id = demande(StatutDemande.EN_ATTENTE);

        mvc.perform(get("/api/demandes/" + id).with(client("client-a"))).andExpect(status().isOk());
        mvc.perform(get("/api/demandes/" + id).with(client("client-b"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/demandes/" + id).with(personnel())).andExpect(status().isOk());
    }

    @Test
    void demandeInconnue_renvoie404() throws Exception {
        mvc.perform(get("/api/demandes/99999").with(personnel())).andExpect(status().isNotFound());
    }

    // ---------- Statuts ----------

    @Test
    void transitionInterdite_renvoie409() throws Exception {
        Long id = demande(StatutDemande.EN_ATTENTE);

        changerStatut(id, "{\"statut\":\"ACCEPTEE\"}").andExpect(status().isConflict());
    }

    @Test
    void refusSansMotif_renvoie400() throws Exception {
        Long id = demande(StatutDemande.EN_ETUDE);

        changerStatut(id, "{\"statut\":\"REFUSEE\"}").andExpect(status().isBadRequest());
    }

    @Test
    void finaliser_previentMs1_etPublieEvenement() throws Exception {
        Long id = demande(StatutDemande.ACCEPTEE);

        changerStatut(id, "{\"statut\":\"FINALISEE\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("FINALISEE"));

        verify(animalClient).changerStatut(eq(1L), argThat(r -> "ADOPTE".equals(r.nouveauStatut())));
        verify(eventPublisher).publier(eq("adoption.finalisee"), anyString(), any());
    }

    @Test
    void finaliser_ms1Arrete_renvoie503_etLaDemandeResteAcceptee() throws Exception {
        Long id = demande(StatutDemande.ACCEPTEE);
        doThrow(ServiceUnavailableException.class).when(animalClient).changerStatut(anyLong(), any());

        changerStatut(id, "{\"statut\":\"FINALISEE\"}").andExpect(status().isServiceUnavailable());

        assertEquals(StatutDemande.ACCEPTEE, repository.findById(id).orElseThrow().getStatut());
        verify(eventPublisher, never()).publier(any(), any(), any());
    }

    // ---------- Outils ----------

    private ResultActions creerDemande() throws Exception {
        return mvc.perform(post("/api/demandes").with(client("client-a"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"animalId\":1}"));
    }

    private ResultActions changerStatut(Long id, String corps) throws Exception {
        return mvc.perform(put("/api/demandes/" + id + "/statut").with(personnel())
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private void animalAvecStatut(String statut) {
        when(animalClient.getAnimal(anyLong()))
                .thenReturn(new AnimalDto(1L, "Max", "CHIEN", "PETIT", 1, true, true, statut));
    }

    private Long demande(StatutDemande statut) {
        DemandeAdoption d = new DemandeAdoption();
        d.setAnimalId(1L);
        d.setClientId("client-a");
        d.setClientEmail("client-a@test.com");
        d = repository.save(d);
        d.setStatut(statut);   // apres la creation, qui met EN_ATTENTE
        return repository.save(d).getId();
    }

    private RequestPostProcessor client(String id) {
        return jwt().jwt(j -> j.subject(id).claim("email", id + "@test.com"))
                .authorities(new SimpleGrantedAuthority("ROLE_CLIENT"));
    }

    private RequestPostProcessor personnel() {
        return jwt().jwt(j -> j.subject("personnel-1"))
                .authorities(new SimpleGrantedAuthority("ROLE_PERSONNEL"));
    }
}