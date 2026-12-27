package com.awd.utilisateurs.service;

import com.awd.utilisateurs.common.exception.ConflitMetierException;
import com.awd.utilisateurs.common.exception.InscriptionRefuseeException;
import com.awd.utilisateurs.common.exception.KeycloakIndisponibleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.util.List;
import java.util.Map;

/** Cree, met a jour et supprime les comptes dans Keycloak avec le client "ms8-utilisateurs". */
@Service
public class KeycloakService {

    private static final Logger LOG = LoggerFactory.getLogger(KeycloakService.class);

    private final RestClient keycloak;
    private final String realm;
    private final String clientId;
    private final String clientSecret;

    public KeycloakService(@Value("${keycloak.admin.url}") String url,
                           @Value("${keycloak.admin.realm}") String realm,
                           @Value("${keycloak.admin.client-id}") String clientId,
                           @Value("${keycloak.admin.client-secret}") String clientSecret) {
        this.keycloak = RestClient.builder().baseUrl(url).build();
        this.realm = realm;
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    /** @return le keycloakId du compte cree */
    public String creerCompte(String email, String prenom, String nom, String motDePasse) {
        Map<String, Object> compte = Map.of(
                "username", email,
                "email", email,
                "firstName", prenom,
                "lastName", nom,
                "enabled", true,
                "emailVerified", true,
                "credentials", List.of(Map.of("type", "password", "value", motDePasse, "temporary", false)));
        try {
            String token = tokenDeMs8();
            URI adresse = keycloak.post()
                    .uri("/admin/realms/{realm}/users", realm)
                    .headers(h -> h.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(compte)
                    .retrieve()
                    .toBodilessEntity()
                    .getHeaders()
                    .getLocation();
            String chemin = adresse.getPath();
            return chemin.substring(chemin.lastIndexOf('/') + 1);
        } catch (HttpClientErrorException.Conflict e) {
            throw new ConflitMetierException("Un compte existe deja avec l'e-mail " + email);
        } catch (HttpClientErrorException.BadRequest e) {
            throw new InscriptionRefuseeException("Keycloak refuse ce compte : verifier le nom, "
                    + "le prenom, l'e-mail et le mot de passe");
        } catch (RestClientException e) {
            LOG.error("Creation du compte impossible dans Keycloak : {}", e.getMessage());
            throw new KeycloakIndisponibleException("Keycloak indisponible ou mal configure "
                    + "(verifier qu'il est demarre et que KEYCLOAK_CLIENT_SECRET est correct)", e);
        }
    }

    /**
     * Recopie le prenom, le nom et l'e-mail du profil MS8 dans le compte Keycloak,
     * pour que le jeton (et donc le nom affiche dans l'application) reste a jour.
     */
    public void mettreAJourCompte(String keycloakId, String email, String prenom, String nom) {
        Map<String, Object> modifications = Map.of(
                "email", email,
                "firstName", prenom,
                "lastName", nom);
        try {
            String token = tokenDeMs8();
            keycloak.put()
                    .uri("/admin/realms/{realm}/users/{id}", realm, keycloakId)
                    .headers(h -> h.setBearerAuth(token))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(modifications)
                    .retrieve()
                    .toBodilessEntity();
        } catch (HttpClientErrorException.Conflict e) {
            throw new ConflitMetierException("L'e-mail " + email + " est deja utilise par un autre compte");
        } catch (HttpClientErrorException.NotFound e) {
            // Profil relie a un compte supprime dans Keycloak : on garde la modification dans MS8.
            LOG.warn("Compte Keycloak {} introuvable : profil MS8 modifie seul", keycloakId);
        } catch (RestClientException e) {
            LOG.error("Mise a jour du compte Keycloak {} impossible : {}", keycloakId, e.getMessage());
            throw new KeycloakIndisponibleException("Keycloak indisponible : le profil n'a pas ete modifie", e);
        }
    }

    /** Annule une creation quand l'enregistrement dans MS8 a echoue. */
    public void supprimerCompte(String keycloakId) {
        try {
            String token = tokenDeMs8();
            keycloak.delete()
                    .uri("/admin/realms/{realm}/users/{id}", realm, keycloakId)
                    .headers(h -> h.setBearerAuth(token))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException e) {
            LOG.error("Compte Keycloak {} a supprimer a la main : {}", keycloakId, e.getMessage());
        }
    }

    private String tokenDeMs8() {
        MultiValueMap<String, String> formulaire = new LinkedMultiValueMap<>();
        formulaire.add("grant_type", "client_credentials");
        formulaire.add("client_id", clientId);
        formulaire.add("client_secret", clientSecret);
        Map<?, ?> reponse = keycloak.post()
                .uri("/realms/{realm}/protocol/openid-connect/token", realm)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formulaire)
                .retrieve()
                .body(Map.class);
        return String.valueOf(reponse.get("access_token"));
    }
}