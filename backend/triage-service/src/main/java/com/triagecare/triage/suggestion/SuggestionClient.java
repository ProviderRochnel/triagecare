package com.triagecare.triage.suggestion;

/** Appel interne à l'ai-service. Remplacé par un client simulé dans les tests. */
public interface SuggestionClient {

    /**
     * Demande une suggestion pour un résumé clinique non identifiant.
     *
     * @throws AiServiceUnavailableException si l'ai-service ne répond pas ou répond de façon inexploitable
     */
    SuggestionResult suggest(ClinicalSummary summary);
}
