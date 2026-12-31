package com.triagecare.ai.embedding;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Réglages du RAG ({@code triagecare.rag}).
 *
 * @param embeddingModel modèle de vectorisation, enregistré avec chaque protocole importé
 * @param embeddingDimensions taille des vecteurs ; doit correspondre à la colonne {@code vector(768)}
 * @param topK nombre maximal de passages transmis au LLM
 * @param minSimilarity similarité cosinus minimale d'un passage pour être jugé pertinent (RG-04)
 * @param maxChunkChars taille maximale d'un passage, en caractères
 */
@Validated
@ConfigurationProperties("triagecare.rag")
public record RagProperties(
        @NotBlank String embeddingModel,
        @DefaultValue("768") @Min(64) @Max(3072) int embeddingDimensions,
        @DefaultValue("5") @Min(1) @Max(20) int topK,
        @DefaultValue("0.5") @DecimalMin("0.0") @DecimalMax("1.0") double minSimilarity,
        @DefaultValue("1200") @Min(200) @Max(8000) int maxChunkChars) {}
