package com.awd.ms3_familles.Client;

import com.awd.ms3_familles.dto.UtilisateurDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms8-utilisateurs")
public interface UtilisateurClient {
    @GetMapping("/api/utilisateurs/{id}")
    UtilisateurDto getById(@PathVariable("id") Long id);
}