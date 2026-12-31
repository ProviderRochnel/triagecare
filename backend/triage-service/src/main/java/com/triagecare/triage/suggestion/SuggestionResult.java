package com.triagecare.triage.suggestion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.util.List;

/** Réponse de l'ai-service à {@code POST /internal/suggestions}. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SuggestionResult(
        AiSuggestionStatus status,
        String message,
        Content suggestion,
        String model,
        String promptVersion,
        List<PassageReference> passages,
        Instant generatedAt) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Content(
            List<Hypothesis> hypotheses,
            @JsonProperty("conduite_a_tenir") List<String> conduct,
            Orientation orientation,
            List<SourceReference> sources) {}
}
