package com.awd.dons.repository;

import com.awd.dons.entity.Donateur;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DonateurRepository extends MongoRepository<Donateur, String> {

    boolean existsByEmailIgnoreCase(String email);
}