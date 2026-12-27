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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:integration_ms4;MODE=MySQL;DATABASE_TO_LOWER=TRUE",
        "ms4.mail.compte=veto-test"})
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

    @Test
    @org.springframework.transaction.annotation.Transactional
    void seulLeCompteConfigureEstAssocieAuxSoins() throws Exception {
        var jour = LocalDate.now();
        var dossier = dossiers.save(new DossierMedical(73L, "VET-0073", jour));
        for (String compte : List.of("veto-test", "autre")) {
            when(decoder.decode(compte)).thenReturn(Jwt.withTokenValue(compte).header("alg", "RS256")
                    .subject(compte).claim("realm_access", Map.of("roles", List.of("PERSONNEL")))
                    .claim("groups", List.of("/veterinaire")).build());
            mvc.perform(post("/api/vet/consultations").header("Authorization", "Bearer " + compte)
                    .contentType(MediaType.APPLICATION_JSON).content("""
                        {"dossierId":%d,"dateConsultation":"%s","motif":"Test"}
                        """.formatted(dossier.getId(), jour))).andExpect(status().isCreated());
            mvc.perform(post("/api/vet/vaccinations").header("Authorization", "Bearer " + compte)
                    .contentType(MediaType.APPLICATION_JSON).content("""
                        {"dossierId":%d,"vaccin":"Test","dateVaccination":"%s","dateRappel":"%s"}
                        """.formatted(dossier.getId(), jour, jour.plusDays(1)))).andExpect(status().isCreated());
        }
        rappels.verifierRappels();
        for (String type : List.of("consultation.enregistree", "vaccination.rappel")) {
            var messages = jdbc.queryForList("select enveloppe from evenement_veterinaire where event_type=? order by id",
                    String.class, type);
            assertThat(messages.stream().filter(s -> s.contains("veto-test")).count()).isEqualTo(1);
            assertThat(messages).noneMatch(s -> s.contains("autre"));
        }
    }

    @ParameterizedTest
    @CsvSource({"consultations,consultation", "vaccinations,vaccination", "treatments,traitement"})
    @org.springframework.transaction.annotation.Transactional
    void corrigePuisAnnuleUnSoinAvecUneTrace(String type, String table) throws Exception {
        var jour = LocalDate.now().minusDays(1);
        var dossier = dossiers.save(new DossierMedical(79L, "VET-0079", jour));
        for (String role : List.of("ADMIN", "PERSONNEL")) {
            when(decoder.decode(role)).thenReturn(Jwt.withTokenValue(role).header("alg", "RS256")
                    .subject("compte-" + role).claim("realm_access", Map.of("roles", List.of(role)))
                    .claim("groups", List.of("veterinaire")).build());
        }
        String chemin = "/api/vet/" + type;
        String personnel = "Bearer PERSONNEL";
        String admin = "Bearer ADMIN";
        String details = switch (type) {
            case "consultations" -> """
                    "dateConsultation":"%s","motif":"Contrôle"
                    """.formatted(jour);
            case "vaccinations" -> """
                    "dateVaccination":"%s","dateRappel":"%s","vaccin":"Contrôle"
                    """.formatted(jour, jour.plusDays(2));
            default -> """
                    "dateDebut":"%s","medicament":"Contrôle","posologie":"Test"
                    """.formatted(jour);
        };
        var reponse = mvc.perform(post(chemin).header("Authorization", personnel).contentType(MediaType.APPLICATION_JSON)
                .content("{\"dossierId\":" + dossier.getId() + "," + details + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse();
        long id = mapper.readTree(reponse.getContentAsString()).get("id").asLong();
        String entree = chemin + "/" + id;
        String correction = "{" + details.replace("Contrôle", "Corrigé") + "}";
        var modifier = type.equals("vaccinations") ? patch(entree) : put(entree);
        mvc.perform(modifier.header("Authorization", personnel).contentType(MediaType.APPLICATION_JSON)
                .content(correction)).andExpect(status().isOk());
        String annulation = entree + "/annulation";
        mvc.perform(post(annulation).header("Authorization", personnel).contentType(MediaType.APPLICATION_JSON)
                .content("{\"motif\":\"Doublon\"}")).andExpect(status().isForbidden());
        mvc.perform(post(annulation).header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"motif\":\"   \"}")).andExpect(status().isBadRequest());

        if (type.equals("vaccinations")) {
            rappels.verifierRappels();
            assertThat(jdbc.queryForObject("select count(*) from rappel_en_attente where vaccination_id = ?",
                    Integer.class, id)).isOne();
        }

        mvc.perform(post(annulation).header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"motif\":\"Doublon\"}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/vet/records/" + dossier.getId() + "/" + type).header("Authorization", personnel))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(post(annulation).header("Authorization", admin).contentType(MediaType.APPLICATION_JSON)
                .content("{\"motif\":\"Doublon\"}")).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from " + table + " where id = ?", Integer.class, id)).isOne();
        assertThat(jdbc.queryForObject("""
                select motif from annulation_soin where type_soin = ? and soin_id = ? and auteur = ?
                """, String.class, type, id, "compte-ADMIN")).isEqualTo("Doublon");
        String historique = "/api/vet/records/" + dossier.getId() + "/annulations";
        mvc.perform(get(historique).header("Authorization", personnel)).andExpect(status().isForbidden());
        mvc.perform(get(historique).header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value(type))
                .andExpect(jsonPath("$[0].soinId").value(id))
                .andExpect(jsonPath("$[0].libelle").value("Corrigé"))
                .andExpect(jsonPath("$[0].motif").value("Doublon"))
                .andExpect(jsonPath("$[0].auteur").value("compte-ADMIN"))
                .andExpect(jsonPath("$[0].annuleLe").isString());
        var autreDossier = dossiers.save(new DossierMedical(80L, "VET-0080", jour));
        mvc.perform(get("/api/vet/records/" + autreDossier.getId() + "/annulations").header("Authorization", admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        if (type.equals("vaccinations")) {
            rappels.verifierRappels();
            assertThat(jdbc.queryForObject("select count(*) from rappel_en_attente where vaccination_id = ?",
                    Integer.class, id)).isZero();
        }
    }

    private int nombreEnAttente() {
        return jdbc.queryForObject("select count(*) from evenement_veterinaire", Integer.class);
    }
}
