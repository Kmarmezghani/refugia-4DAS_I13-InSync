package com.awd.notifications.controller;

import com.awd.notifications.common.config.Acces;
import com.awd.notifications.common.config.SecurityConfig;
import com.awd.notifications.common.exception.NotificationNotFoundException;
import com.awd.notifications.entity.Notification;
import com.awd.notifications.entity.StatutNotification;
import com.awd.notifications.repository.NotificationRepository;
import com.awd.notifications.service.NotificationQueryService;
import com.awd.notifications.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifie les regles du contrat d'API : 401 sans token, 403 mauvais role ou mauvais destinataire. */
@WebMvcTest(NotificationController.class)
@Import({SecurityConfig.class, Acces.class})
class NotificationControllerSecurityTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    NotificationQueryService queryService;
    @MockitoBean
    NotificationService notificationService;
    @MockitoBean
    NotificationRepository repository;
    @MockitoBean
    JwtDecoder jwtDecoder;

    /** Un utilisateur connecte : "sub" = keycloakId, avec ses roles. */
    private static RequestPostProcessor utilisateur(String keycloakId, String... roles) {
        SimpleGrantedAuthority[] autorites = java.util.Arrays.stream(roles)
                .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                .toArray(SimpleGrantedAuthority[]::new);
        return SecurityMockMvcRequestPostProcessors.jwt()
                .jwt(j -> j.subject(keycloakId))
                .authorities(autorites);
    }

    private static Notification notificationDe(String destinataireId) {
        return Notification.builder().id("n1").destinataireId(destinataireId)
                .statut(StatutNotification.ENVOYEE).build();
    }

    // ----- liste complete : ADMIN -----

    @Test
    void listeCompleteSansTokenDonne401() throws Exception {
        mvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
    }

    @Test
    void listeCompleteParUnClientDonne403() throws Exception {
        mvc.perform(get("/api/notifications").with(utilisateur("u1", "CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void listeCompleteParLePersonnelDonne403() throws Exception {
        mvc.perform(get("/api/notifications").with(utilisateur("u2", "PERSONNEL")))
                .andExpect(status().isForbidden());
    }

    @Test
    void listeCompleteParUnAdminDonne200() throws Exception {
        when(queryService.lister(any(), any(), anyInt(), anyInt())).thenReturn(Page.empty());
        mvc.perform(get("/api/notifications").with(utilisateur("a1", "ADMIN", "PERSONNEL")))
                .andExpect(status().isOk());
    }

    // ----- mes notifications : l'identifiant vient du token -----

    @Test
    void mesNotificationsUtiliseLeSubDuToken() throws Exception {
        when(queryService.mesNotifications(any(), anyBoolean(), any(), anyInt(), anyInt()))
                .thenReturn(Page.empty());
        mvc.perform(get("/api/notifications/moi").param("userId", "pirate")
                        .with(utilisateur("user-1", "CLIENT")))
                .andExpect(status().isOk());
        verify(queryService).mesNotifications(eq("user-1"), eq(false), isNull(), eq(0), eq(10));
    }

    @Test
    void mesNotificationsDuPersonnelInclutCellesDuRole() throws Exception {
        when(queryService.mesNotifications(any(), eq(true), any(), anyInt(), anyInt()))
                .thenReturn(Page.empty());
        mvc.perform(get("/api/notifications/moi").with(utilisateur("staff-1", "PERSONNEL")))
                .andExpect(status().isOk());
        verify(queryService).mesNotifications(eq("staff-1"), eq(true), isNull(), eq(0), eq(10));
    }

    @Test
    void mesNotificationsSansTokenDonne401() throws Exception {
        mvc.perform(get("/api/notifications/moi")).andExpect(status().isUnauthorized());
    }

    // ----- detail : son destinataire, PERSONNEL, ADMIN -----

    @Test
    void detailParLeDestinataireDonne200() throws Exception {
        when(repository.findById("n1")).thenReturn(Optional.of(notificationDe("user-1")));
        when(queryService.trouver("n1")).thenReturn(notificationDe("user-1"));
        mvc.perform(get("/api/notifications/n1").with(utilisateur("user-1", "CLIENT")))
                .andExpect(status().isOk());
    }

    @Test
    void detailParUnAutreClientDonne403() throws Exception {
        when(repository.findById("n1")).thenReturn(Optional.of(notificationDe("user-1")));
        mvc.perform(get("/api/notifications/n1").with(utilisateur("autre", "CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void detailParLePersonnelDonne200() throws Exception {
        when(queryService.trouver("n1")).thenReturn(notificationDe("user-1"));
        mvc.perform(get("/api/notifications/n1").with(utilisateur("staff-1", "PERSONNEL")))
                .andExpect(status().isOk());
    }

    @Test
    void detailInconnuDonne404() throws Exception {
        when(repository.findById("x")).thenReturn(Optional.empty());
        when(queryService.trouver("x")).thenThrow(new NotificationNotFoundException("x"));
        mvc.perform(get("/api/notifications/x").with(utilisateur("user-1", "CLIENT")))
                .andExpect(status().isNotFound());
    }

    // ----- marquer comme lue : son destinataire seulement -----

    @Test
    void marquerLueParLeDestinataireDonne200() throws Exception {
        when(repository.findById("n1")).thenReturn(Optional.of(notificationDe("user-1")));
        when(queryService.marquerLue("n1")).thenReturn(notificationDe("user-1"));
        mvc.perform(patch("/api/notifications/n1/lue").with(utilisateur("user-1", "CLIENT")))
                .andExpect(status().isOk());
    }

    @Test
    void marquerLueParUnAutreDonne403() throws Exception {
        when(repository.findById("n1")).thenReturn(Optional.of(notificationDe("user-1")));
        mvc.perform(patch("/api/notifications/n1/lue").with(utilisateur("autre", "ADMIN", "PERSONNEL")))
                .andExpect(status().isForbidden());
    }

    // ----- renvoyer : ADMIN -----

    @Test
    void renvoyerParUnClientDonne403() throws Exception {
        mvc.perform(post("/api/notifications/n1/renvoyer").with(utilisateur("user-1", "CLIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void renvoyerParUnAdminDonne200() throws Exception {
        when(notificationService.renvoyer("n1")).thenReturn(notificationDe("user-1"));
        mvc.perform(post("/api/notifications/n1/renvoyer").with(utilisateur("a1", "ADMIN", "PERSONNEL")))
                .andExpect(status().isOk());
    }
}
