package com.awd.utilisateurs.service;

import com.awd.utilisateurs.common.exception.ConflitMetierException;
import com.awd.utilisateurs.common.exception.RessourceIntrouvableException;
import com.awd.utilisateurs.dto.*;
import com.awd.utilisateurs.entity.StatutCompte;
import com.awd.utilisateurs.entity.TypeUtilisateur;
import com.awd.utilisateurs.entity.Utilisateur;
import com.awd.utilisateurs.mapper.UtilisateurMapper;
import com.awd.utilisateurs.repository.ActionAdministrationRepository;
import com.awd.utilisateurs.repository.UtilisateurRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class UtilisateurService {

    public static final int TAILLE_PAGE_MAX = 50;

    /** Auteur quand personne n'est connecte (inscription publique). */
    public static final String AUTEUR_PAR_DEFAUT = "SYSTEME";

    private final UtilisateurRepository utilisateurRepository;
    private final ActionAdministrationRepository actionRepository;
    private final KeycloakService keycloakService;

    public UtilisateurService(UtilisateurRepository utilisateurRepository,
                              ActionAdministrationRepository actionRepository,
                              KeycloakService keycloakService) {
        this.utilisateurRepository = utilisateurRepository;
        this.actionRepository = actionRepository;
        this.keycloakService = keycloakService;
    }

    // ---------- lecture ----------

    @Transactional(readOnly = true)
    public PageResponse<UtilisateurResume> lister(TypeUtilisateur type, StatutCompte statut, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), TAILLE_PAGE_MAX),
                Sort.by("nom").ascending().and(Sort.by("prenom")).and(Sort.by("id")));
        Page<Utilisateur> resultat;
        if (type != null && statut != null) {
            resultat = utilisateurRepository.findByTypeAndStatut(type, statut, pageable);
        } else if (type != null) {
            resultat = utilisateurRepository.findByType(type, pageable);
        } else if (statut != null) {
            resultat = utilisateurRepository.findByStatut(statut, pageable);
        } else {
            resultat = utilisateurRepository.findAll(pageable);
        }
        return PageResponse.of(resultat.map(UtilisateurMapper::toResume));
    }

    @Transactional(readOnly = true)
    public UtilisateurResponse detail(Long id) {
        return UtilisateurMapper.toResponse(trouver(id));
    }

    @Transactional(readOnly = true)
    public UtilisateurResponse parKeycloakId(String keycloakId) {
        return utilisateurRepository.findByKeycloakId(keycloakId)
                .map(UtilisateurMapper::toResponse)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Aucun utilisateur relié au compte Keycloak " + keycloakId));
    }

    @Transactional(readOnly = true)
    public PreferencesDto preferences(Long id) {
        return UtilisateurMapper.toDto(trouver(id).getPreferences());
    }

    @Transactional(readOnly = true)
    public List<ActionResponse> journal(Long id) {
        trouver(id);
        return actionRepository.findByUtilisateurIdOrderByDateActionAscIdAsc(id).stream()
                .map(UtilisateurMapper::toResponse)
                .toList();
    }

    // ---------- écriture ----------

    /** POST : 409 si l'e-mail ou le compte Keycloak est déjà utilisé. */
    public UtilisateurResponse creer(UtilisateurRequest r) {
        String email = r.email().trim().toLowerCase();
        if (utilisateurRepository.existsByEmail(email)) {
            throw new ConflitMetierException("Un utilisateur existe déjà avec l'e-mail " + email);
        }
        if (r.keycloakId() != null && !r.keycloakId().isBlank()
                && utilisateurRepository.existsByKeycloakId(r.keycloakId().trim())) {
            throw new ConflitMetierException("Ce compte Keycloak est déjà relié à un autre profil");
        }
        Utilisateur u = Utilisateur.nouveau(r.keycloakId(), r.nom().trim(), r.prenom().trim(), email,
                r.telephone(), UtilisateurMapper.toEntity(r.adresse()), r.type(), auteurConnecte());
        return UtilisateurMapper.toResponse(utilisateurRepository.save(u));
    }

    /**
     * PUT : modifie le profil ; 409 si le nouvel e-mail appartient à quelqu'un d'autre.
     * Le compte Keycloak est mis à jour aussi (nom affiché, e-mail de connexion).
     * Si Keycloak refuse ou ne répond pas, l'exception annule la modification dans MS8.
     */
    public UtilisateurResponse modifierProfil(Long id, ProfilRequest r) {
        Utilisateur u = trouver(id);
        String email = r.email().trim().toLowerCase();
        utilisateurRepository.findByEmail(email)
                .filter(autre -> !autre.getId().equals(id))
                .ifPresent(autre -> {
                    throw new ConflitMetierException("L'e-mail " + email + " est déjà utilisé");
                });
        u.modifierProfil(r.nom().trim(), r.prenom().trim(), email, r.telephone(),
                UtilisateurMapper.toEntity(r.adresse()));
        if (u.getKeycloakId() != null) {
            keycloakService.mettreAJourCompte(u.getKeycloakId(), u.getEmail(), u.getPrenom(), u.getNom());
        }
        return UtilisateurMapper.toResponse(u);
    }

    public PreferencesDto modifierPreferences(Long id, PreferencesDto r) {
        Utilisateur u = trouver(id);
        u.modifierPreferences(UtilisateurMapper.toEntity(r));
        return UtilisateurMapper.toDto(u.getPreferences());
    }

    /** PATCH /statut : transition contrôlée (409 sinon), motif obligatoire pour suspendre ou désactiver. */
    public UtilisateurResponse changerStatut(Long id, ChangementStatutCompteRequest r) {
        Utilisateur u = trouver(id);
        u.changerStatut(r.nouveauStatut(), r.motif(), auteurConnecte());
        return UtilisateurMapper.toResponse(u);
    }

    /**
     * PATCH /type : change le type dans MS8 et le rôle dans Keycloak.
     * Keycloak est appelé en dernier : s'il échoue, l'exception annule aussi le changement dans MS8.
     */
    public UtilisateurResponse changerType(Long id, ChangementTypeRequest r) {
        Utilisateur u = trouver(id);
        String auteur = auteurConnecte();
        if (auteur.equals(u.getKeycloakId())) {
            throw new ConflitMetierException("Vous ne pouvez pas changer le type de votre propre compte");
        }
        u.changerType(r.nouveauType(), r.motif(), auteur);
        utilisateurRepository.flush();
        if (u.getKeycloakId() != null) {
            keycloakService.appliquerRole(u.getKeycloakId(), roleKeycloak(r.nouveauType()));
        }
        return UtilisateurMapper.toResponse(u);
    }

    /** PATCH /keycloak : relie le profil à un compte Keycloak ; 409 si déjà relié ou si le compte est pris. */
    public UtilisateurResponse lierKeycloak(Long id, LiaisonKeycloakRequest r) {
        Utilisateur u = trouver(id);
        String keycloakId = r.keycloakId().trim();
        if (utilisateurRepository.existsByKeycloakId(keycloakId)) {
            throw new ConflitMetierException("Ce compte Keycloak est déjà relié à un autre profil");
        }
        u.lierKeycloak(keycloakId, auteurConnecte());
        return UtilisateurMapper.toResponse(u);
    }

    // ---------- utilitaires ----------

    /** Rôle Keycloak qui correspond au type ; null = simple client. */
    private static String roleKeycloak(TypeUtilisateur type) {
        return switch (type) {
            case PERSONNEL -> "PERSONNEL";
            case ADMIN -> "ADMIN";
            default -> null;
        };
    }

    private Utilisateur trouver(Long id) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> RessourceIntrouvableException.utilisateur(id));
    }

    /** keycloakId (sub du jeton) de la personne connectée, ou SYSTEME pour une inscription publique. */
    static String auteurConnecte() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return AUTEUR_PAR_DEFAUT;
        }
        return auth.getName();
    }
}