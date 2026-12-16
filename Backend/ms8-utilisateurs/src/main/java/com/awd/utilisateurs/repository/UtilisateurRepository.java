package com.awd.utilisateurs.repository;

import com.awd.utilisateurs.entity.StatutCompte;
import com.awd.utilisateurs.entity.TypeUtilisateur;
import com.awd.utilisateurs.entity.Utilisateur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByKeycloakId(String keycloakId);

    Optional<Utilisateur> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByKeycloakId(String keycloakId);

    Page<Utilisateur> findByType(TypeUtilisateur type, Pageable pageable);

    Page<Utilisateur> findByStatut(StatutCompte statut, Pageable pageable);

    Page<Utilisateur> findByTypeAndStatut(TypeUtilisateur type, StatutCompte statut, Pageable pageable);
}