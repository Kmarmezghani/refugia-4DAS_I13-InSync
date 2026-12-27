package com.awd.dons.client;

import com.awd.dons.dto.AnimalDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms1-animaux")          // = spring.application.name de MS1
public interface AnimalClient {

    @GetMapping("/api/animaux/{id}")         // GET /api/animaux/{id} de MS1
    AnimalDTO findById(@PathVariable("id") Long id);
}