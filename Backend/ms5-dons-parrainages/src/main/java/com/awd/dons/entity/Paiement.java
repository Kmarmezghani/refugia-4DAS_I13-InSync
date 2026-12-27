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

@Document(collection = "paiements")
@Getter
@Setter
@NoArgsConstructor
public class Paiement {

    @Id
    private String id;

    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal montant;

    private LocalDateTime datePaiement;

    private ModePaiement modePaiement;

    private StatutPaiement statut;

    @Indexed
    private String donId;

    @Indexed
    private String parrainageId;

    private Recu recu;
}