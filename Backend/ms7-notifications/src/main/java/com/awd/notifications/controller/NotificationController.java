package com.awd.notifications.controller;

import com.awd.notifications.common.config.Acces;
import com.awd.notifications.dto.NotificationResponse;
import com.awd.notifications.entity.StatutNotification;
import com.awd.notifications.mapper.NotificationMapper;
import com.awd.notifications.service.NotificationQueryService;
import com.awd.notifications.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.web.PagedModel;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Validated
public class NotificationController {

    private final NotificationQueryService service;
    private final NotificationService notificationService;

    @Operation(summary = "Mes notifications (le personnel voit aussi celles adressées au rôle PERSONNEL)")
    @GetMapping("/moi")
    @PreAuthorize("hasAnyRole('CLIENT','PERSONNEL','ADMIN')")
    public PagedModel<NotificationResponse> mesNotifications(
            Authentication authentication,
            @RequestParam(required = false) StatutNotification statut,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        // l'identifiant vient du token (sub), jamais de la requete
        return new PagedModel<>(service.mesNotifications(authentication.getName(),
                        Acces.estPersonnel(authentication), statut, page, size)
                .map(NotificationMapper::toResponse));
    }

    @Operation(summary = "Détail d'une notification (son destinataire, PERSONNEL, ADMIN)")
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('PERSONNEL') or @acces.monNotification(#id, authentication)")
    public NotificationResponse detail(@PathVariable String id) {
        return NotificationMapper.toResponse(service.trouver(id));
    }

    @Operation(summary = "Marquer une notification comme lue (son destinataire)")
    @PatchMapping("/{id}/lue")
    @PreAuthorize("@acces.monNotification(#id, authentication)")
    public NotificationResponse marquerLue(@PathVariable String id) {
        return NotificationMapper.toResponse(service.marquerLue(id));
    }

    @Operation(summary = "Renvoyer une notification en ECHEC (ADMIN)")
    @PostMapping("/{id}/renvoyer")
    @PreAuthorize("hasRole('ADMIN')")
    public NotificationResponse renvoyer(@PathVariable String id) {
        return NotificationMapper.toResponse(notificationService.renvoyer(id));
    }

    @Operation(summary = "Liste complète des notifications (ADMIN)")
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PagedModel<NotificationResponse> lister(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) StatutNotification statut,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return new PagedModel<>(service.lister(type, statut, page, size)
                .map(NotificationMapper::toResponse));
    }
}
