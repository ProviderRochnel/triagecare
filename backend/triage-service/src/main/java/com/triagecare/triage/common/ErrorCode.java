package com.triagecare.triage.common;

import org.springframework.http.HttpStatus;

/** Codes d'erreur métier renvoyés dans le champ {@code code} des réponses ProblemDetail. */
public enum ErrorCode {
    VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Requête invalide"),
    MALFORMED_REQUEST(HttpStatus.BAD_REQUEST, "Requête illisible"),
    INVALID_PATIENT_AGE(HttpStatus.BAD_REQUEST, "Âge du patient invalide"),
    PREGNANCY_REQUIRES_FEMALE(HttpStatus.BAD_REQUEST, "Grossesse incompatible avec le sexe"),
    OTHER_SYMPTOM_REQUIRES_DETAIL(HttpStatus.BAD_REQUEST, "Symptôme à préciser"),
    PATIENT_NOT_FOUND(HttpStatus.NOT_FOUND, "Patient introuvable"),
    CONSULTATION_NOT_FOUND(HttpStatus.NOT_FOUND, "Consultation introuvable"),
    INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT, "Changement de statut impossible"),
    SUGGESTION_NOT_ALLOWED(HttpStatus.CONFLICT, "Suggestion impossible à ce stade"),
    CONCURRENT_MODIFICATION(HttpStatus.CONFLICT, "Modification concurrente"),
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
