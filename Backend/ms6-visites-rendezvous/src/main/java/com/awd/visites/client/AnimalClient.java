package com.awd.visites.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms1-animaux")
public interface AnimalClient {

    @GetMapping("/api/animaux/{id}")
    AnimalDto getAnimal(@PathVariable("id") Long id);
}