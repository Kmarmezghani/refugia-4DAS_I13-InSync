package com.awd.veterinaire;

import com.netflix.discovery.EurekaClient;
import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "ms4.ms1.base-url=")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN")
@ActiveProfiles("test")
class SuiviVeterinaireApplicationTest {
    @Autowired MockMvc mvc;
    @Autowired ApplicationContext context;
    @Autowired CircuitBreaker circuit;
    private static HttpServer ms1;
    private static final AtomicInteger appels = new AtomicInteger();
    private static final AtomicReference<String> autorisation = new AtomicReference<>();

    @DynamicPropertySource
    static void annuaireLocal(DynamicPropertyRegistry registre) throws IOException {
        ms1 = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        ms1.createContext("/api/animaux/", requete -> {
            try (requete) {
                appels.incrementAndGet();
                autorisation.set(requete.getRequestHeaders().getFirst("Authorization"));
                String chemin = requete.getRequestURI().getPath();
                int statut = switch (chemin) {
                    case "/api/animaux/42", "/api/animaux/43", "/api/animaux/44" -> 200;
                    case "/api/animaux/1" -> 404;
                    case "/api/animaux/13" -> 302;
                    default -> 503;
                };
                if (statut == 302) {
                    requete.getResponseHeaders().set("Location", "/api/animaux/42");
                }
                byte[] corps = "{\"id\":42,\"nom\":\"Milo\"}".getBytes(StandardCharsets.UTF_8);
                requete.getResponseHeaders().set("Content-Type", "application/json");
                requete.sendResponseHeaders(statut, corps.length);
                if (chemin.endsWith("/44")) {
                    // Les octets arrivent régulièrement, seul le délai global doit interrompre la lecture.
                    for (byte octet : corps) {
                        requete.getResponseBody().write(octet);
                        requete.getResponseBody().flush();
                        try {
                            Thread.sleep(200);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                    return;
                }
                requete.getResponseBody().write(corps);
            }
        });
        ms1.start();
        registre.add("spring.cloud.discovery.client.simple.instances.ms1-animaux[0].uri",
                () -> "http://127.0.0.1:" + ms1.getAddress().getPort());
    }

    @AfterAll
    static void fermer() {
        ms1.stop(0);
    }

    @BeforeEach
    void initialiser() {
        circuit.reset();
        appels.set(0);
        autorisation.set(null);
    }

    @Test
    void demarreAvecH2EtExposeSwagger() throws Exception {
        assertThat(context.getBeansOfType(EurekaClient.class)).isEmpty();
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").isNotEmpty())
                .andExpect(jsonPath("$.paths['/api/vet/records'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/api/vet/records'].post.responses['503']").exists());
        mvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/swagger-ui/index.html"));
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }

    @Test
    void ouvreUnDossierPourUnAnimalConfirmeParMs1() throws Exception {
        ouvrir(42).andExpect(status().isCreated()).andExpect(jsonPath("$.animalId").value(42));
        assertThat(autorisation.get()).isEqualTo("Bearer jeton-test");
        mvc.perform(get("/api/vet/records/by-animal/42"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.animalId").value(42));
    }

    @Test
    void animalAbsentNeDeclenchePasLeCoupeCircuit() throws Exception {
        ouvrir(1).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Animal introuvable : 1"));
        assertThat(circuit.getMetrics().getNumberOfBufferedCalls()).isZero();
        mvc.perform(get("/api/vet/records/by-animal/1")).andExpect(status().isNotFound());
    }

    @Test
    void coupeLesAppelsSiMs1EstIndisponibleSansCreerDeDossier() throws Exception {
        for (int i = 0; i < 6; i++) {
            ouvrir(12).andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.status").value(503));
        }
        assertThat(circuit.getState()).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(appels.get()).isEqualTo(5);
        mvc.perform(get("/api/vet/records/by-animal/12")).andExpect(status().isNotFound());
    }

    @Test
    void limiteLaDureeTotaleDeLectureDeMs1() throws Exception {
        long debut = System.nanoTime();
        ouvrir(44).andExpect(status().isServiceUnavailable());
        assertThat(Duration.ofNanos(System.nanoTime() - debut))
                .isBetween(Duration.ofMillis(1700), Duration.ofMillis(3500));
        mvc.perform(get("/api/vet/records/by-animal/44")).andExpect(status().isNotFound());
    }

    @Test
    void refuseLesRedirectionsEtLesIdentifiantsIncoherents() throws Exception {
        ouvrir(13).andExpect(status().isServiceUnavailable());
        assertThat(appels.get()).isOne();
        ouvrir(43).andExpect(status().isServiceUnavailable());
    }

    private ResultActions ouvrir(int id) throws Exception {
        return mvc.perform(post("/api/vet/records")
                .with(jwt().jwt(j -> j.tokenValue("jeton-test")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))
                .contentType(MediaType.APPLICATION_JSON).content("{\"animalId\":" + id + "}"));
    }
}
