package com.triagecare.ai.protocol;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;

class ProtocolFileParserTest {

    @Test
    void readsFrontMatterAndContent() {
        ProtocolDocument document = ProtocolFileParser.parse("""
                ---
                title: Fièvre chez l'enfant
                version: 2026.12-demo
                source: Démonstration TriageCare
                ---
                # Fièvre chez l'enfant

                Contenu.
                """);

        assertThat(document.title()).isEqualTo("Fièvre chez l'enfant");
        assertThat(document.version()).isEqualTo("2026.12-demo");
        assertThat(document.source()).isEqualTo("Démonstration TriageCare");
        assertThat(document.content()).startsWith("# Fièvre chez l'enfant").endsWith("Contenu.");
    }

    @Test
    void rejectsAFileWithoutCompleteFrontMatter() {
        assertThatIllegalArgumentException().isThrownBy(() -> ProtocolFileParser.parse("# Sans en-tête"));
        assertThatIllegalArgumentException().isThrownBy(() -> ProtocolFileParser.parse("""
                ---
                title: Sans version
                source: Démonstration
                ---
                Contenu.
                """));
    }
}
