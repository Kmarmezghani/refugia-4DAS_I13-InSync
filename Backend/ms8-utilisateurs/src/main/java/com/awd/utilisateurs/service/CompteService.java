package com.awd.utilisateurs.service;

import com.awd.utilisateurs.common.exception.ConflitMetierException;
import com.awd.utilisateurs.common.exception.InscriptionRefuseeException;
import com.awd.utilisateurs.dto.CreationCompteRequest;
import com.awd.utilisateurs.dto.UtilisateurRequest;
import com.awd.utilisateurs.dto.UtilisateurResponse;
import com.awd.utilisateurs.entity.TypeUtilisateur;
import com.awd.utilisateurs.repository.UtilisateurRepository;
import org.springframework.stereotype.Service;

/** Inscription : le compte est cree dans Keycloak ET dans MS8, ou nulle part. */
@Service
public class CompteService {

    private final KeycloakService keycloak;
    private final UtilisateurService utilisateurs;
    private final UtilisateurRepository repository;

    public CompteService(KeycloakService keycloak, UtilisateurService utilisateurs,
                         UtilisateurRepository repository) {
        this.keycloak = keycloak;
        this.utilisateurs = utilisateurs;
        this.repository = repository;
    }

    public UtilisateurResponse inscrire(CreationCompteRequest r) {
        TypeUtilisateur type = r.type() == null ? TypeUtilisateur.ADOPTANT : r.type();
        if (type == TypeUtilisateur.PERSONNEL || type == TypeUtilisateur.ADMIN) {
            throw new InscriptionRefuseeException("Le type " + type + " ne peut pas etre choisi a l'inscription");
        }
        String email = r.email().trim().toLowerCase();
        if (repository.existsByEmail(email)) {
            throw new ConflitMetierException("Un utilisateur existe deja avec l'e-mail " + email);
        }
        String keycloakId = keycloak.creerCompte(email, r.prenom().trim(), r.nom().trim(), r.motDePasse());
        try {
            return utilisateurs.creer(new UtilisateurRequest(keycloakId, r.nom(), r.prenom(), email,
                    r.telephone(), r.adresse(), type));
        } catch (RuntimeException e) {
            keycloak.supprimerCompte(keycloakId);
            throw e;
        }
    }
}
