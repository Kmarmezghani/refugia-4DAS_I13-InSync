package com.awd.veterinaire.dto;

import java.time.Instant;

public record AnnulationSoinResponse(String type, long soinId, String libelle, String motif,
                                     String auteur, Instant annuleLe) {}
