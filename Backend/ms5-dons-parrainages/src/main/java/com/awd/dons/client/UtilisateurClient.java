package com.awd.dons.client;

import com.awd.dons.dto.UtilisateurDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms8-utilisateurs")
public interface UtilisateurClient {

    @GetMapping("/api/utilisateurs/keycloak/{id}")
    UtilisateurDTO findById(@PathVariable("id") String id);
}
