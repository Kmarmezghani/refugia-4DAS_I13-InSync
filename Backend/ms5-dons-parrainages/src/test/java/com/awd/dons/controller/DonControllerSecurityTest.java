package com.awd.dons.controller;

import com.awd.dons.common.exception.ConflictException;
import com.awd.dons.common.exception.GlobalExceptionHandler;
import com.awd.dons.common.exception.ResourceNotFoundException;
import com.awd.dons.config.SecurityConfig;
import com.awd.dons.service.DonService;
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

@WebMvcTest(DonController.class)
class DonControllerSecurityTest {

    @Configuration
    @Import({DonController.class, SecurityConfig.class, GlobalExceptionHandler.class})
    static class Config {
    }

    private static final String DON_VALIDE = """
            {"donateurId": "kc-amine", "animalId": 1, "montant": 50.00, "message": "Pour les soins"}
            """;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    DonService donService;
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
    void creerUnDonSansTokenDonne401() throws Exception {
        mvc.perform(post("/api/dons").contentType(MediaType.APPLICATION_JSON).content(DON_VALIDE))
                .andExpect(status().isUnauthorized());
        verify(donService, never()).creer(any());
    }

    @Test
    void unClientPeutCreerUnDon() throws Exception {
        mvc.perform(post("/api/dons").with(utilisateur("kc-amine", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(DON_VALIDE))
                .andExpect(status().isCreated());
        verify(donService).creer(any());
    }

    @Test
    void unDonSansDonateurDonne400() throws Exception {
        mvc.perform(post("/api/dons").with(utilisateur("kc-amine", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"animalId": 1, "montant": 50.00}
                                """))
                .andExpect(status().isBadRequest());
        verify(donService, never()).creer(any());
    }

    @Test
    void laListeDeTousLesDonsEstInterditeAuClient() throws Exception {
        mvc.perform(get("/api/dons").with(utilisateur("kc-amine", "CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void lePersonnelVoitTousLesDons() throws Exception {
        when(donService.rechercher(any(), any())).thenReturn(List.of());
        mvc.perform(get("/api/dons").with(utilisateur("kc-ahmed", "PERSONNEL")))
                .andExpect(status().isOk());
    }

    @Test
    void mesDonsSansTokenDonne401() throws Exception {
        mvc.perform(get("/api/dons/mes-dons")).andExpect(status().isUnauthorized());
    }

    @Test
    void mesDonsUtiliseLIdentifiantDuToken() throws Exception {
        when(donService.mesDons("kc-amine")).thenReturn(List.of());
        mvc.perform(get("/api/dons/mes-dons").param("donateurId", "pirate")
                        .with(utilisateur("kc-amine", "CLIENT")))
                .andExpect(status().isOk());
        verify(donService).mesDons("kc-amine");
        verify(donService, never()).getById(any());
    }

    @Test
    void unClientNePeutPasAnnulerUnDon() throws Exception {
        mvc.perform(patch("/api/dons/d1/annuler").with(utilisateur("kc-amine", "CLIENT")))
                .andExpect(status().isForbidden());
        verify(donService, never()).annuler(any());
    }

    @Test
    void lePersonnelPeutAnnulerUnDon() throws Exception {
        mvc.perform(patch("/api/dons/d1/annuler").with(utilisateur("kc-ahmed", "PERSONNEL")))
                .andExpect(status().isOk());
        verify(donService).annuler("d1");
    }

    @Test
    void payerUnDonDejaPayeDonne409() throws Exception {
        when(donService.payerDon(eq("d1"), any())).thenThrow(new ConflictException("Don déjà payé"));
        mvc.perform(post("/api/dons/d1/paiements").with(utilisateur("kc-amine", "CLIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"modePaiement": "CARTE"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void unDonInconnuDonne404() throws Exception {
        when(donService.getById("x")).thenThrow(new ResourceNotFoundException("Don x introuvable"));
        mvc.perform(get("/api/dons/x").with(utilisateur("kc-amine", "CLIENT")))
                .andExpect(status().isNotFound());
    }
}