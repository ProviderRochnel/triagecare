package com.triagecare.ai.suggestion;

/** Issue d'une demande de suggestion. */
public enum SuggestionStatus {
    /** Suggestion sourcée, conforme à tous les contrôles. */
    SUGGESTED,
    /** Aucun passage pertinent ou réponse sans source : « information insuffisante » (RG-04, CA-02). */
    INSUFFICIENT_INFORMATION,
    /** Réponse écartée par les contrôles : posologie, source inventée ou format invalide (RG-04, RG-05). */
    REJECTED
}
