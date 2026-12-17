package com.awd.utilisateurs.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

/** Erreurs renvoyées au même format que MS1 : timestamp, status, error, message, path. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    public record ErrorResponse(LocalDateTime timestamp, int status, String error, String message, String path) {
    }

    @ExceptionHandler(RessourceIntrouvableException.class)
    public ResponseEntity<ErrorResponse> introuvable(RessourceIntrouvableException e, HttpServletRequest req) {
        return reponse(HttpStatus.NOT_FOUND, e.getMessage(), req);
    }

    @ExceptionHandler(ConflitMetierException.class)
    public ResponseEntity<ErrorResponse> conflit(ConflitMetierException e, HttpServletRequest req) {
        return reponse(HttpStatus.CONFLICT, e.getMessage(), req);
    }

    @ExceptionHandler(InscriptionRefuseeException.class)
    public ResponseEntity<ErrorResponse> refusee(InscriptionRefuseeException e, HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST, e.getMessage(), req);
    }

    @ExceptionHandler(KeycloakIndisponibleException.class)
    public ResponseEntity<ErrorResponse> keycloak(KeycloakIndisponibleException e, HttpServletRequest req) {
        return reponse(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage(), req);
    }

    /** Filet de sécurité : contrainte d'unicité violée en base (e-mail ou keycloakId en double). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> integrite(DataIntegrityViolationException e, HttpServletRequest req) {
        return reponse(HttpStatus.CONFLICT, "Donnée déjà utilisée (e-mail ou compte Keycloak)", req);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> validation(MethodArgumentNotValidException e, HttpServletRequest req) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + " : " + f.getDefaultMessage())
                .collect(Collectors.joining(", "));
        return reponse(HttpStatus.BAD_REQUEST, message, req);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> illisible(HttpMessageNotReadableException e, HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST,
                "Corps de requête illisible ou valeur inconnue (vérifier les énumérations)", req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> typeIncorrect(MethodArgumentTypeMismatchException e, HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST, "Paramètre invalide : " + e.getName(), req);
    }

    private static ResponseEntity<ErrorResponse> reponse(HttpStatus status, String message, HttpServletRequest req) {
        return ResponseEntity.status(status).body(new ErrorResponse(LocalDateTime.now(), status.value(),
                status.getReasonPhrase(), message, req.getRequestURI()));
    }
}