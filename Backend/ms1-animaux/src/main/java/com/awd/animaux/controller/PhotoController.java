package com.awd.animaux.controller;

import com.awd.animaux.common.security.SecurityConfig;
import com.awd.animaux.dto.PhotoRequest;
import com.awd.animaux.dto.PhotoResponse;
import com.awd.animaux.service.AnimalService;
import com.awd.animaux.service.StockagePhotos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;

@RestController
@RequestMapping("/api/animaux")
@Tag(name = "Photos", description = "Photos d'un animal (5 au maximum) : par adresse web ou envoyées depuis le PC")
public class PhotoController {

    private final AnimalService service;
    private final StockagePhotos stockage;

    public PhotoController(AnimalService service, StockagePhotos stockage) {
        this.service = service;
        this.stockage = stockage;
    }

    @PostMapping("/{id}/photos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(SecurityConfig.PERSONNEL)
    @Operation(summary = "Ajouter une photo par son adresse web (PERSONNEL ; 5 au maximum, 409 au-delà)")
    public PhotoResponse ajouterPhoto(@PathVariable Long id, @Valid @RequestBody PhotoRequest request) {
        return service.ajouterPhoto(id, request);
    }

    @PostMapping(value = "/{id}/photos/fichier", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(SecurityConfig.PERSONNEL)
    @Operation(summary = "Envoyer une photo depuis le PC (PERSONNEL ; JPEG, PNG ou WebP, 5 Mo ; 400 si refusée, 409 au-delà de 5 photos)")
    public PhotoResponse ajouterPhotoFichier(@PathVariable Long id,
                                             @RequestParam("fichier") MultipartFile fichier,
                                             @RequestParam(defaultValue = "false") boolean principale) {
        return service.ajouterPhotoFichier(id, fichier, principale);
    }

    @GetMapping("/photos/fichiers/{nom:.+}")
    @SecurityRequirements
    @Operation(summary = "Afficher une photo envoyée depuis le PC (public : utilisée par les balises <img>)")
    public ResponseEntity<Resource> fichier(@PathVariable String nom) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(StockagePhotos.typeDe(nom)))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(stockage.lire(nom));
    }

    @DeleteMapping("/{id}/photos/{photoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(SecurityConfig.PERSONNEL)
    @Operation(summary = "Retirer une photo (PERSONNEL ; supprime aussi le fichier envoyé depuis le PC)")
    public void retirerPhoto(@PathVariable Long id, @PathVariable Long photoId) {
        service.retirerPhoto(id, photoId);
    }
}