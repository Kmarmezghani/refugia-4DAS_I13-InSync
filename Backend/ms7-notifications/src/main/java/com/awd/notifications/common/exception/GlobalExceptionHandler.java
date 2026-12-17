package com.awd.notifications.common.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NotificationNotFoundException.class)
    public ResponseEntity<ApiError> introuvable(NotificationNotFoundException ex, HttpServletRequest req) {
        return reponse(HttpStatus.NOT_FOUND, ex.getMessage(), req);
    }

    @ExceptionHandler(NotificationNonRenvoyableException.class)
    public ResponseEntity<ApiError> nonRenvoyable(NotificationNonRenvoyableException ex, HttpServletRequest req) {
        return reponse(HttpStatus.CONFLICT, ex.getMessage(), req);
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, ConstraintViolationException.class})
    public ResponseEntity<ApiError> requeteInvalide(Exception ex, HttpServletRequest req) {
        return reponse(HttpStatus.BAD_REQUEST, "Paramètre invalide : " + ex.getMessage(), req);
    }

    private ResponseEntity<ApiError> reponse(HttpStatus status, String message, HttpServletRequest req) {
        ApiError erreur = new ApiError(LocalDateTime.now(), status.value(),
                status.getReasonPhrase(), message, req.getRequestURI());
        return ResponseEntity.status(status).body(erreur);
    }
}