package com.triagecare.triage.suggestion;

import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/** Client HTTP de l'ai-service ; toute erreur est convertie en {@link AiServiceUnavailableException}. */
class RestSuggestionClient implements SuggestionClient {

    static final String PATH = "/internal/suggestions";

    private final RestClient restClient;

    RestSuggestionClient(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public SuggestionResult suggest(ClinicalSummary summary) {
        SuggestionResult result;
        try {
            result = restClient.post()
                    .uri(PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(summary)
                    .retrieve()
                    .body(SuggestionResult.class);
        } catch (RuntimeException e) {
            throw new AiServiceUnavailableException("Appel à l'ai-service en échec : " + e.getMessage(), e);
        }
        if (result == null || result.status() == null) {
            throw new AiServiceUnavailableException("Réponse de l'ai-service vide ou sans statut", null);
        }
        return result;
    }
}
