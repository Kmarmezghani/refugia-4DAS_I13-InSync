package com.awd.dons.controller;

import com.awd.dons.common.exception.ConflictException;
import com.awd.dons.common.exception.GlobalExceptionHandler;
import com.awd.dons.config.SecurityConfig;
import com.awd.dons.service.ParrainageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Arrays;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ParrainageController.class)
class ParrainageControllerSecurityTest {

    @Configuration
    @Import({ParrainageController.class, SecurityConfig.class, GlobalExceptionHandler.class})
    static class Config {
    }

    private static final String TERMINER = """
            {"statut": "TERMINE", "motif": "Demande du donateur"}
            """;

    private static final String PAIEMENT = """
            {"modePaiement": "CARTE"}
            """;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ParrainageService parrainageService;
    @MockitoBean
    JwtDecoder jwtDecoder;

    private static RequestPostProcessor utilisateur(String keycloakId, String... roles) {
        SimpleGrantedAuthority[] autorites = Arrays.stream(roles)
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                .toArray(SimpleGrantedAuthority[]::new);
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(j -> j.subject(keycloakId))
                .authorities(autorites);
    }

    @Test
    void laListeDesParrainagesSansTokenDonne401() throws Exception {
        mvc.perform(get("/api/parrainages")).andExpect(status().isUnauthorized());
    }

    @Test
    void unClientPeutCreerUnParrainage() throws Exception {
        mvc.perform(post("/api/parrainages").with(utilisateur("kc-amine", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"donateurId": "kc-amine", "animalId": 1, "montantMensuel": 50.00}
                                """))
                .andExpect(status().isCreated());
        verify(parrainageService).creer(any());
    }

    @Test
    void unDoublonDeParrainageDonne409() throws Exception {
        when(parrainageService.creer(any())).thenThrow(new ConflictException("Déjà parrainé"));
        mvc.perform(post("/api/parrainages").with(utilisateur("kc-amine", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"donateurId": "kc-amine", "animalId": 1, "montantMensuel": 50.00}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void laListeDeTousLesParrainagesEstInterditeAuClient() throws Exception {
        mvc.perform(get("/api/parrainages").with(utilisateur("kc-amine", "CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void lePersonnelVoitTousLesParrainages() throws Exception {
        when(parrainageService.rechercher(any(), any())).thenReturn(List.of());
        mvc.perform(get("/api/parrainages").with(utilisateur("kc-ahmed", "PERSONNEL")))
                .andExpect(status().isOk());
    }

    @Test
    void mesParrainagesSansTokenDonne401() throws Exception {
        mvc.perform(get("/api/parrainages/mes-parrainages")).andExpect(status().isUnauthorized());
    }

    @Test
    void mesParrainagesUtiliseLIdentifiantDuToken() throws Exception {
        when(parrainageService.mesParrainages("kc-amine")).thenReturn(List.of());
        mvc.perform(get("/api/parrainages/mes-parrainages").with(utilisateur("kc-amine", "CLIENT")))
                .andExpect(status().isOk());
        verify(parrainageService).mesParrainages("kc-amine");
        verify(parrainageService, never()).getById(any());
    }

    @Test
    void unClientNePeutPasTerminerUnParrainage() throws Exception {
        mvc.perform(patch("/api/parrainages/p1/statut").with(utilisateur("kc-amine", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(TERMINER))
                .andExpect(status().isForbidden());
        verify(parrainageService, never()).changerStatut(any(), any());
    }

    @Test
    void lePersonnelPeutTerminerUnParrainage() throws Exception {
        mvc.perform(patch("/api/parrainages/p1/statut").with(utilisateur("kc-ahmed", "PERSONNEL"))
                        .contentType(MediaType.APPLICATION_JSON).content(TERMINER))
                .andExpect(status().isOk());
        verify(parrainageService).changerStatut(eq("p1"), any());
    }

    @Test
    void unClientPeutPayerSonMois() throws Exception {
        mvc.perform(post("/api/parrainages/p1/paiements").with(utilisateur("kc-amine", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(PAIEMENT))
                .andExpect(status().isCreated());
        verify(parrainageService).payerMois(eq("p1"), any());
    }

    @Test
    void payerDeuxFoisLeMemeMoisDonne409() throws Exception {
        when(parrainageService.payerMois(eq("p1"), any()))
                .thenThrow(new ConflictException("Le mois en cours est déjà payé"));
        mvc.perform(post("/api/parrainages/p1/paiements").with(utilisateur("kc-amine", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(PAIEMENT))
                .andExpect(status().isConflict());
    }
}