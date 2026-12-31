package com.triagecare.ai.protocol;

/** Passage retrouvé par la recherche sémantique, avec son document d'origine et sa similarité (0 à 1). */
public record RetrievedPassage(
        String document, String version, String section, String content, double similarity) {}
