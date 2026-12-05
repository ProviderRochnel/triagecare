package com.triagecare.triage.suggestion;

/** L'ai-service n'a pas fourni de réponse exploitable (panne, délai dépassé, erreur HTTP). */
public class AiServiceUnavailableException extends RuntimeException {

    public AiServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
