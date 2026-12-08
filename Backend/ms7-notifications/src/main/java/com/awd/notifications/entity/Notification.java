package com.awd.notifications.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Document(collection = "notifications")
@CompoundIndex(
        name = "idempotence_idx",
        def = "{'eventId': 1, 'canal': 1, 'destinataireId': 1, 'role': 1}",
        unique = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    private String id;

    private String eventId;
    private String typeEvenement;

    private String destinataireId;
    private String destinataireEmail;
    private String role;

    private Canal canal;
    private String titre;
    private String message;

    private StatutNotification statut;
    private LocalDateTime dateCreation;
    private LocalDateTime dateEnvoi;
}
