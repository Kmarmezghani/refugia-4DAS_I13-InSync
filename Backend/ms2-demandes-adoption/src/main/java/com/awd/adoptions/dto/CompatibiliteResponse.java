package com.awd.adoptions.dto;

import java.util.List;

public record CompatibiliteResponse(Long demandeId, Long animalId, int scoreTotal,
                                    List<CritereScore> criteres) {
}