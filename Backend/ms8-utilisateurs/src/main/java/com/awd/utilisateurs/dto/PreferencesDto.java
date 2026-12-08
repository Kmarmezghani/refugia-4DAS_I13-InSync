package com.awd.utilisateurs.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Préférences : lues par GET et envoyées par PUT /api/utilisateurs/{id}/preferences. */
public record PreferencesDto(
        @NotNull Boolean notificationsEmail,
        @NotNull Boolean notificationsSms,
        @NotNull Boolean newsletter,
        @Pattern(regexp = "fr|en|ar", message = "langue acceptée : fr, en ou ar") String langue
) {
}