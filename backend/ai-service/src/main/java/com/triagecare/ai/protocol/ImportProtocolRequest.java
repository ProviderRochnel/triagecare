package com.triagecare.ai.protocol;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Import d'un protocole en texte ou Markdown (F-12). Les titres Markdown délimitent les sections citées. */
public record ImportProtocolRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 50) String version,
        @NotBlank @Size(max = 500) String source,
        @NotBlank @Size(max = 500_000) String content) {

    ProtocolDocument toDocument() {
        return new ProtocolDocument(title.strip(), version.strip(), source.strip(), content);
    }
}
