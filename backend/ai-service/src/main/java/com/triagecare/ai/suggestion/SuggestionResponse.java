package com.triagecare.ai.suggestion;

import java.time.Instant;
import java.util.List;

/**
 * Réponse de l'ai-service, avec ce qu'il faut tracer (RG-06) : modèle, version du prompt,
 * passages consultés et date. {@code suggestion} n'est renseignée que si le statut est
 * {@code SUGGESTED} ; {@code message} explique sinon pourquoi rien n'est proposé.
 *
 * @param model modèle interrogé ; {@code null} si aucun passage pertinent n'a justifié d'appel au LLM
 */
public record SuggestionResponse(
        SuggestionStatus status,
        String message,
        Suggestion suggestion,
        String model,
        String promptVersion,
        List<PassageReference> passages,
        Instant generatedAt) {

    /** Passage transmis au LLM, avec son score de similarité. */
    public record PassageReference(String document, String version, String section, double similarity) {}
}
