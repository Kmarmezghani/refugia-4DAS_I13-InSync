package com.awd.ms3_familles;

import com.awd.ms3_familles.Client.*;
import com.awd.ms3_familles.dto.*;
import com.awd.ms3_familles.messaging.EventPublisher;
import com.awd.ms3_familles.service.FamilleService;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.circuitbreaker.NoFallbackAvailableException;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CompletionException;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiSecurityTest {

    @Autowired MockMvc mvc;
    @Autowired FamilleService familles;
    @MockitoBean AnimalClient animalClient;
    @MockitoBean UtilisateurClient utilisateurClient;
    @MockitoBean EventPublisher publisher;
    @MockitoBean JwtDecoder jwtDecoder;

    Long familleId;

    @BeforeEach
    void preparer() {
        when(utilisateurClient.getById(1L)).thenReturn(new UtilisateurDto(
                1L, "kc-1", "Test", "Famille", "t@test.com", "20000000", null, "ACTIF"));
        familleId = familles.creerFamille(
                new FamilleRequest(1L, 2, new ArrayList<>(List.of("CHIEN")))).getId();
    }

    // a fake logged-in user with one role
    private RequestPostProcessor connecte(String role, String id) {
        return jwt().jwt(j -> j.subject(id))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private String placement() {
        return """
            {"animalId":1,"familleId":%d,"dateDebut":"%s","dateFinPrevue":"%s"}
            """.formatted(familleId, LocalDate.now(), LocalDate.now().plusDays(5));
    }

    // ---------- security ----------
    @Test
    void sansConnexion_401() throws Exception {
        mvc.perform(get("/api/familles")).andExpect(status().isUnauthorized());
    }

    @Test
    void clientNeGerePas_403() throws Exception {
        mvc.perform(get("/api/familles").with(connecte("CLIENT", "kc-1")))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/placements").with(connecte("CLIENT", "kc-1"))
                        .contentType(MediaType.APPLICATION_JSON).content(placement()))
                .andExpect(status().isForbidden());
    }

    @Test
    void personnelEtAdmin_200() throws Exception {
        for (String role : List.of("PERSONNEL", "ADMIN")) {
            mvc.perform(get("/api/familles").with(connecte(role, "staff")))
                    .andExpect(status().isOk());
        }
    }

    @Test
    void clientVoitSaFamille_200() throws Exception {
        mvc.perform(get("/api/familles/ma-famille").with(connecte("CLIENT", "kc-1")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/familles/{id}/placements", familleId)
                        .with(connecte("CLIENT", "kc-1")))
                .andExpect(status().isOk());
    }

    @Test
    void clientNeVoitPasLesAutres_403() throws Exception {
        mvc.perform(get("/api/familles/{id}/placements", familleId)
                        .with(connecte("CLIENT", "kc-autre")))
                .andExpect(status().isForbidden());
    }

    // ---------- errors ----------
    @Test
    void donneesInvalides_400() throws Exception {
        mvc.perform(post("/api/familles").with(connecte("PERSONNEL", "staff"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.path").value("/api/familles"));
    }

    @Test
    void familleInconnue_404() throws Exception {
        mvc.perform(get("/api/familles/999999").with(connecte("PERSONNEL", "staff")))
                .andExpect(status().isNotFound());
    }

    @Test
    void deuxiemeFamilleMemeUtilisateur_409() throws Exception {
        mvc.perform(post("/api/familles").with(connecte("PERSONNEL", "staff"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"utilisateurId\":1,\"capacite\":1}"))
                .andExpect(status().isConflict());
    }

    @Test
    void animalInconnu_404() throws Exception {
        var notFound = new NoFallbackAvailableException(
                "test", new CompletionException(mock(FeignException.NotFound.class)));
        when(animalClient.getAnimalById(1L)).thenThrow(notFound);
        mvc.perform(post("/api/placements").with(connecte("PERSONNEL", "staff"))
                        .contentType(MediaType.APPLICATION_JSON).content(placement()))
                .andExpect(status().isNotFound());
    }

    @Test
    void ms1EnPanne_503() throws Exception {
        when(animalClient.getAnimalById(1L)).thenThrow(
                new NoFallbackAvailableException("test", new RuntimeException("down")));
        mvc.perform(post("/api/placements").with(connecte("PERSONNEL", "staff"))
                        .contentType(MediaType.APPLICATION_JSON).content(placement()))
                .andExpect(status().isServiceUnavailable());
        verify(publisher, never()).placementCree(any());
    }
}