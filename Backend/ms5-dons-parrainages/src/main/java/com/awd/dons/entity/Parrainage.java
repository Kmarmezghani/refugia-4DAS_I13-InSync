package com.awd.dons.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.LocalDate;

@Document(collection = "parrainages")
@Getter
@Setter
@NoArgsConstructor
public class Parrainage {

    @Id
    private String id;

    @Indexed
    private String donateurId;

    private String donateurEmail;

    private Long animalId;

    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal montantMensuel;

    private LocalDate dateDebut;

    private LocalDate dateFin;

    private StatutParrainage statut;
}