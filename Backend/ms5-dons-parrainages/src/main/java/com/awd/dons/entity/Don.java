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
import java.time.LocalDateTime;

@Document(collection = "dons")
@Getter
@Setter
@NoArgsConstructor
public class Don {

    @Id
    private String id;

    @Indexed
    private String donateurId;

    private String donateurEmail;

    private Long animalId;

    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal montant;

    private StatutDon statut;

    private LocalDateTime dateDon;

    private String message;
}