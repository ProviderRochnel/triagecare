package com.triagecare.triage.common;

/** Violation d'une règle métier ; le message est destiné à l'utilisateur (en français). */
public class DomainException extends RuntimeException {

    private final ErrorCode code;

    public DomainException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    public ErrorCode code() {
        return code;
    }
}
