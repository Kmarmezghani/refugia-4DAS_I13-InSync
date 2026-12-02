package com.awd.adoptions.client;

import com.awd.adoptions.common.exception.*;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.springframework.stereotype.Component;

@Component
public class AnimalErrorDecoder implements ErrorDecoder {

    @Override
    public Exception decode(String methodKey, Response response) {
        return switch (response.status()) {
            case 404 -> new ResourceNotFoundException("Animal introuvable dans MS1");
            case 409 -> new ConflictException("MS1 refuse l'opération (statut de l'animal incompatible)");
            case 400 -> new BadRequestException("Requête refusée par MS1");
            default  -> new ServiceUnavailableException("Service Animaux indisponible");
        };
    }
}