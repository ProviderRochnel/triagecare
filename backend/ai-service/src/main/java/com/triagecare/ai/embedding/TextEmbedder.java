package com.triagecare.ai.embedding;

import java.util.List;

/**
 * Vectorisation des textes pour le RAG. Les passages et les requêtes sont vectorisés différemment
 * (tâches « document » et « requête »), ce qui améliore la pertinence de la recherche.
 */
public interface TextEmbedder {

    List<float[]> embedDocuments(List<String> texts);

    /** Vectorise plusieurs requêtes en un seul appel au modèle. */
    List<float[]> embedQueries(List<String> texts);

    default float[] embedQuery(String text) {
        return embedQueries(List.of(text)).getFirst();
    }

    /** Nom du modèle de vectorisation, conservé avec chaque protocole indexé. */
    String modelName();
}
