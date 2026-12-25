package com.awd.veterinaire;

import com.awd.veterinaire.dto.ConsultationRequest;
import com.awd.veterinaire.entity.DossierMedical;
import com.awd.veterinaire.entity.Vaccination;
import com.awd.veterinaire.repository.DossierMedicalRepository;
import com.awd.veterinaire.repository.VaccinationRepository;
import com.awd.veterinaire.service.ConsultationService;
import com.awd.veterinaire.service.PublicationRabbit;
import com.awd.veterinaire.service.RappelVaccinationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:integration_ms4;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class IntegrationMs4Test {
    @Autowired MockMvc mvc;
    @MockitoBean JwtDecoder decoder;
    @MockitoBean RabbitTemplate rabbit;
    @Autowired ConsultationService consultations;
    @Autowired DossierMedicalRepository dossiers;
    @Autowired VaccinationRepository vaccinations;
    @Autowired RappelVaccinationService rappels;
    @Autowired PublicationRabbit publication;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;
    @Autowired ObjectMapper mapper;

    @Test
    void swaggerPublicEtAccesReserveAuPersonnel() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.keycloak.flows.password.tokenUrl")
                        .value("http://localhost:8085/realms/RefugiaKeycloack/protocol/openid-connect/token"))
                .andExpect(jsonPath("$.security[0].keycloak").isArray());

        String chemin = "/api/vet/vaccinations/reminders";
        mvc.perform(get(chemin)).andExpect(status().isUnauthorized());
        for (String role : List.of("CLIENT", "PERSONNEL")) {
            when(decoder.decode(role)).thenReturn(Jwt.withTokenValue(role).header("alg", "RS256")
                    .subject("utilisateur").claim("realm_access", Map.of("roles", List.of(role))).build());
        }
        mvc.perform(get(chemin).header("Authorization", "Bearer CLIENT")).andExpect(status().isForbidden());
        mvc.perform(get(chemin).header("Authorization", "Bearer PERSONNEL")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({
            "CLIENT,veterinaire,403,403",
            "PERSONNEL,accueil,200,403",
            "PERSONNEL,/autre/veterinaire,200,403",
            "PERSONNEL,veterinaire,200,404",
            "PERSONNEL,/veterinaire,200,404",
            "ADMIN,accueil,200,404"
    })
    void controleLectureEtEcriture(String role, String groupe, int lecture, int ecriture) throws Exception {
        when(decoder.decode("test")).thenReturn(Jwt.withTokenValue("test").header("alg", "RS256")
                .subject("utilisateur").claim("realm_access", Map.of("roles", List.of(role)))
                .claim("groups", List.of(groupe)).build());
        String jeton = "Bearer test";
        mvc.perform(get("/api/vet/vaccinations/reminders").header("Authorization", jeton))
                .andExpect(status().is(lecture));
        // Un dossier inexistant donne 404 seulement si l'autorisation a été accordée.
        mvc.perform(patch("/api/vet/records/99999").header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"notesGenerales\":\"Test\"}"))
                .andExpect(status().is(ecriture));
        mvc.perform(post("/api/vet/consultations").header("Authorization", jeton)
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"dossierId":99999,"dateConsultation":"2026-11-25","motif":"Test"}
                                """))
                .andExpect(status().is(ecriture));
    }

    @Test
    void publieLesDeuxContratsEtConserveLeMemeIdentifiantApresUnRetour() throws Exception {
        LocalDate jour = LocalDate.now();
        var dossier = dossiers.save(new DossierMedical(42L, "VET-0042", jour));
        var demande = new ConsultationRequest(dossier.getId(), jour, "Contrôle", null, null, null, null);
        transactions.executeWithoutResult(tx -> {
            consultations.enregistrer(demande);
            tx.setRollbackOnly();
        });
        assertThat(nombreEnAttente()).isZero();
        var consultation = consultations.enregistrer(demande);
        vaccinations.save(new Vaccination(dossier, "Rage", jour, jour.plusDays(7), jour));
        rappels.verifierRappels();
        rappels.verifierRappels();
        assertThat(nombreEnAttente()).isEqualTo(2);

        List<JsonNode> messages = new ArrayList<>();
        doAnswer(invocation -> {
            String cle = invocation.getArgument(1);
            Message message = invocation.getArgument(2);
            CorrelationData suivi = invocation.getArgument(3);
            assertThat(message.getMessageProperties().getContentType()).isEqualTo("application/json");
            JsonNode json = mapper.readTree(message.getBody());
            assertThat(json.get("eventType").asText()).isEqualTo(cle);
            UUID.fromString(json.get("eventId").asText());
            Instant.parse(json.get("occurredAt").asText());
            messages.add(json);
            if (messages.size() == 1) {
                suivi.setReturned(new ReturnedMessage(message, 312, "NO_ROUTE", "refuge.events", cle));
            }
            suivi.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbit).send(eq("refuge.events"), anyString(), any(Message.class), any(CorrelationData.class));

        publication.publier();
        assertThat(nombreEnAttente()).isOne();
        publication.publier();
        assertThat(nombreEnAttente()).isZero();
        assertThat(messages).hasSize(3);
        assertThat(messages.get(2)).isEqualTo(messages.get(0));
        assertThat(messages.get(0).get("eventId")).isNotEqualTo(messages.get(1).get("eventId"));
        assertThat(messages.get(0).get("eventType").asText()).isEqualTo("consultation.enregistree");
        assertThat(messages.get(0).get("data")).isEqualTo(mapper.readTree("""
                {"animalId":42,"consultationId":%d,"date":"%s"}
                """.formatted(consultation.id(), jour)));
        assertThat(messages.get(1).get("eventType").asText()).isEqualTo("vaccination.rappel");
        assertThat(messages.get(1).get("data")).isEqualTo(mapper.readTree("""
                {"animalId":42,"vaccin":"Rage","dateRappel":"%s"}
                """.formatted(jour.plusDays(7))));
    }

    private int nombreEnAttente() {
        return jdbc.queryForObject("select count(*) from evenement_veterinaire", Integer.class);
    }
}
