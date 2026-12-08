package com.awd.utilisateurs.repository;

import com.awd.utilisateurs.entity.ActionAdministration;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ActionAdministrationRepository extends JpaRepository<ActionAdministration, Long> {

    List<ActionAdministration> findByUtilisateurIdOrderByDateActionAscIdAsc(Long utilisateurId);
}