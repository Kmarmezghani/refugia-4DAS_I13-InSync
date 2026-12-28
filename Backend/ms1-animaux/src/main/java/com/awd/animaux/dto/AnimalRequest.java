package com.awd.animaux.dto;

import com.awd.animaux.entity.Espece;
import com.awd.animaux.entity.Sexe;
import com.awd.animaux.entity.Taille;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

/** Corps de POST et PUT /api/animaux. Le statut ne se change pas ici (PATCH /statut). */
public record AnimalRequest(
        @NotBlank @Size(max = 60) String nom,
        @NotNull Espece espece,
        @Size(max = 60) String race,
        @NotNull Sexe sexe,
        @PastOrPresent(message = "ne peut pas être dans le futur") LocalDate dateNaissance,
        @NotNull Taille taille,
        @Size(max = 1000) String description,
        @NotNull @Min(1) @Max(5) Integer niveauEnergie,
        @NotNull Boolean ententeEnfants,
        @NotNull Boolean ententeAutresAnimaux,
        @PastOrPresent(message = "ne peut pas être dans le futur") LocalDate dateArrivee
) {

    /**
     * Un animal ne peut pas arriver au refuge avant sa naissance.
     * Date de naissance inconnue (animal trouvé) : pas de contrôle. Date d'arrivée vide : aujourd'hui.
     */
    @JsonIgnore
    @AssertTrue(message = "la date d'arrivée au refuge ne peut pas être avant la date de naissance")
    public boolean isDatesCoherentes() {
        if (dateNaissance == null) {
            return true;
        }
        LocalDate arrivee = dateArrivee != null ? dateArrivee : LocalDate.now();
        return !arrivee.isBefore(dateNaissance);
    }
}