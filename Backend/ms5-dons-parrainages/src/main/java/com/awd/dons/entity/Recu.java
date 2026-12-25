package com.awd.dons.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.mongodb.core.mapping.FieldType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class Recu {

    @Indexed(unique = true, sparse = true)
    private String numero;

    private LocalDateTime dateEmission;

    @Field(targetType = FieldType.DECIMAL128)
    private BigDecimal montant;
}