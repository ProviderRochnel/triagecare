package com.triagecare.triage.suggestion;

/** Issue d'une demande de suggestion à l'ai-service. */
public enum AiSuggestionStatus {
    /** Suggestion sourcée, présentée au soignant pour validation (F-07). */
    SUGGESTED,
    /** Les protocoles ne couvrent pas la situation (RG-04) : « information insuffisante ». */
    INSUFFICIENT_INFORMATION,
    /** Réponse de l'IA écartée par les garde-fous (source inconnue, posologie, format). */
    REJECTED,
    /** L'ai-service n'a pas répondu ; les alertes de danger restent valables. */
    UNAVAILABLE
}
