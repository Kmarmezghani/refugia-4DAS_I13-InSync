package com.awd.notifications.controller;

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

    @Operation(summary = "Mes notifications (userId temporaire, remplacé par le jeton Keycloak)")
    @GetMapping("/moi")
    public PagedModel<NotificationResponse> mesNotifications(
            @RequestParam String userId,
            @RequestParam(defaultValue = "false") boolean personnel,
            @RequestParam(required = false) StatutNotification statut,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return new PagedModel<>(service.mesNotifications(userId, personnel, statut, page, size)
                .map(NotificationMapper::toResponse));
    }

    @Operation(summary = "Détail d'une notification")
    @GetMapping("/{id}")
    public NotificationResponse detail(@PathVariable String id) {
        return NotificationMapper.toResponse(service.trouver(id));
    }

    @Operation(summary = "Marquer une notification comme lue")
    @PatchMapping("/{id}/lue")
    public NotificationResponse marquerLue(@PathVariable String id) {
        return NotificationMapper.toResponse(service.marquerLue(id));
    }

    @Operation(summary = "Renvoyer une notification en ECHEC (ADMIN)")
    @PostMapping("/{id}/renvoyer")
    public NotificationResponse renvoyer(@PathVariable String id) {
        return NotificationMapper.toResponse(notificationService.renvoyer(id));
    }

    @Operation(summary = "Liste complète des notifications (ADMIN)")
    @GetMapping
    public PagedModel<NotificationResponse> lister(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) StatutNotification statut,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size) {
        return new PagedModel<>(service.lister(type, statut, page, size)
                .map(NotificationMapper::toResponse));
    }
}