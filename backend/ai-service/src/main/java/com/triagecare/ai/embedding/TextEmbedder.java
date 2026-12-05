package com.triagecare.ai.embedding;

import java.util.List;

/**
 * Vectorisation des textes pour le RAG. Les passages et les requêtes sont vectorisés différemment
 * (tâches « document » et « requête »), ce qui améliore la pertinence de la recherche.
 */
public interface TextEmbedder {

    List<float[]> embedDocuments(List<String> texts);

    float[] embedQuery(String text);

    /** Nom du modèle de vectorisation, conservé avec chaque protocole indexé. */
    String modelName();
}
