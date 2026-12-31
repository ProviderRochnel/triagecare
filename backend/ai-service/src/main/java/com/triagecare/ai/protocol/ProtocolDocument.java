package com.triagecare.ai.protocol;

/** Protocole à indexer : titre, version, origine du contenu et texte (Markdown ou texte brut). */
public record ProtocolDocument(String title, String version, String source, String content) {}
