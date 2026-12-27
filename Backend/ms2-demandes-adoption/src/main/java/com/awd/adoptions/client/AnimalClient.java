package com.awd.adoptions.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "ms1-animaux", configuration = FeignTokenConfig.class)
public interface AnimalClient {

    @GetMapping("/api/animaux/{id}")
    AnimalDto getAnimal(@PathVariable("id") Long id);

    @PatchMapping("/api/animaux/{id}/statut")
    void changerStatut(@PathVariable("id") Long id, @RequestBody StatutAnimalRequest request);
}