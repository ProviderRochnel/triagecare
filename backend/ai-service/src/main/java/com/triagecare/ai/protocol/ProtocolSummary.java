package com.triagecare.ai.protocol;

import java.time.Instant;
import java.util.UUID;

/** Protocole indexé, tel que renvoyé par l'API d'administration. */
public record ProtocolSummary(
        UUID id,
        String title,
        String version,
        String source,
        boolean active,
        int chunkCount,
        String embeddingModel,
        Instant importedAt) {}
