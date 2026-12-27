package com.awd.dons.client;

import com.awd.dons.dto.AnimalDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// primary = false : les services utilisent AnimalClientResilient (retry + circuit breaker),
// qui appelle ce client Feign grâce au qualificatif "animalClientFeign".
@FeignClient(name = "ms1-animaux", qualifiers = "animalClientFeign", primary = false)
public interface AnimalClient {

    @GetMapping("/api/animaux/{id}")         // GET /api/animaux/{id} de MS1
    AnimalDTO findById(@PathVariable("id") Long id);
}