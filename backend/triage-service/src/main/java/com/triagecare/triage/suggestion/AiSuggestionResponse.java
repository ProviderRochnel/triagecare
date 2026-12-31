package com.triagecare.triage.suggestion;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.time.Instant;
import java.util.List;

/**
 * Dernière suggestion de l'IA pour une consultation. Hors statut {@code SUGGESTED}, les listes sont
 * vides et {@code message} explique pourquoi (information insuffisante, réponse écartée, IA indisponible).
 */
@JsonPropertyOrder({"status", "message", "orientation", "hypotheses", "conduite_a_tenir", "sources", "model",
        "promptVersion", "createdAt"})
public record AiSuggestionResponse(
        AiSuggestionStatus status,
        String message,
        Orientation orientation,
        List<Hypothesis> hypotheses,
        @JsonProperty("conduite_a_tenir") List<String> conduct,
        List<SourceReference> sources,
        String model,
        String promptVersion,
        Instant createdAt) {}
