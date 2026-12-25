package com.awd.veterinaire;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:parcours_ms4;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@AutoConfigureMockMvc
@ActiveProfiles({"test", "dev"})
class ParcoursPostmanTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    @Test
    @Transactional
    @WithMockUser(authorities = {"ROLE_PERSONNEL", "GROUPE_VETERINAIRE"})
    void rejoueLesRequetesDeLaCollectionEtVerifieLesDroits() throws Exception {
        JsonNode collection = mapper.readTree(Path.of("postman/MS4.postman_collection.json").toFile());
        Map<String, String> variables = new HashMap<>();
        collection.get("variable").forEach(v -> variables.put(v.get("key").asText(), v.get("value").asText()));
        variables.put("gateway", "");
        variables.put("jour", LocalDate.now().toString());
        variables.put("demain", LocalDate.now().plusDays(1).toString());
        Map<String, String> identifiants = Map.of(
                "/api/vet/records", "dossierId", "/api/vet/consultations", "consultationId",
                "/api/vet/vaccinations", "vaccinationId", "/api/vet/treatments", "traitementId");

        assertThat(collection.get("item").size()).isEqualTo(14);
        for (JsonNode etape : collection.get("item")) {
            JsonNode requete = etape.get("request");
            HttpMethod methode = HttpMethod.valueOf(requete.get("method").asText());
            String url = remplacer(requete.get("url").asText(), variables);
            String corps = remplacer(requete.path("body").path("raw").asText(""), variables);
            if (!methode.equals(HttpMethod.GET)) {
                mvc.perform(request(methode, url).with(user("accueil").roles("PERSONNEL"))
                                .contentType(MediaType.APPLICATION_JSON).content(corps))
                        .andExpect(status().isForbidden());
            }
            boolean creation = methode.equals(HttpMethod.POST);
            byte[] reponse = mvc.perform(request(methode, url).contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().is(creation ? 201 : 200))
                    .andReturn().getResponse().getContentAsByteArray();
            if (creation) {
                variables.put(identifiants.get(url), mapper.readTree(reponse).get("id").asText());
            }
        }
    }

    private String remplacer(String texte, Map<String, String> variables) {
        for (var entree : variables.entrySet()) {
            texte = texte.replace("{{" + entree.getKey() + "}}", entree.getValue());
        }
        assertThat(texte).doesNotContain("{{");
        return texte;
    }
}
