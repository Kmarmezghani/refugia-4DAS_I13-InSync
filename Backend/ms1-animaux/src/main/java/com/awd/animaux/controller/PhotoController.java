package com.awd.animaux.controller;

import com.awd.animaux.dto.PhotoRequest;
import com.awd.animaux.dto.PhotoResponse;
import com.awd.animaux.service.AnimalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/animaux")
@Tag(name = "Photos", description = "Photos d'un animal (5 au maximum)")
public class PhotoController {

    private final AnimalService service;

    public PhotoController(AnimalService service) {
        this.service = service;
    }

    @PostMapping("/{id}/photos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Ajouter une photo (5 au maximum, 409 au-delà)")
    public PhotoResponse ajouterPhoto(@PathVariable Long id, @Valid @RequestBody PhotoRequest request) {
        return service.ajouterPhoto(id, request);
    }

    @DeleteMapping("/{id}/photos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Retirer une photo")
    public void retirerPhoto(@PathVariable Long id, @PathVariable Long photoId) {
        service.retirerPhoto(id, photoId);
    }
}