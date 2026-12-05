package com.awd.dons.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;

@Document(collection = "donateurs")
@Getter
@Setter
@NoArgsConstructor
public class Donateur {

    @Id
    private String id;

    private String nom;

    @Indexed(unique = true)
    private String email;

    private String telephone;

    private LocalDate dateInscription;
}