package com.triagecare.ai.common;

import org.springframework.http.HttpStatus;

/** Codes d'erreur métier renvoyés dans le champ {@code code} des réponses ProblemDetail. */
public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Requête invalide"),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, "Requête illisible"),
    PROTOCOL_EMPTY(HttpStatus.BAD_REQUEST, "Protocole vide"),
    PROTOCOL_VERSION_EXISTS(HttpStatus.CONFLICT, "Version de protocole déjà importée"),
    CONCURRENT_MODIFICATION(HttpStatus.CONFLICT, "Modification concurrente"),
    AI_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Service d'IA indisponible"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne");

    private final HttpStatus status;
    private final String title;

    ErrorCode(HttpStatus status, String title) {
        this.status = status;
        this.title = title;
    }

    public HttpStatus status() {
        return status;
    }

    public String title() {
        return title;
    }
}
