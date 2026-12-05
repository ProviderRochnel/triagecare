package com.triagecare.ai.protocol;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class ProtocolChunkerTest {

    private final ProtocolChunker chunker = new ProtocolChunker(400);

    @Test
    void splitsMarkdownBySectionAndKeepsTheHeadingPath() {
        List<ProtocolChunker.Chunk> chunks = chunker.split("""
                # Fièvre chez l'enfant

                Texte d'introduction.

                ## 1. Évaluer la fièvre

                Prendre la température.

                ### Durée

                Plus de sept jours : référer.

                ## 2. Conseils

                Faire boire davantage.
                """);

        assertThat(chunks).extracting(ProtocolChunker.Chunk::section).containsExactly(
                "Fièvre chez l'enfant", "1. Évaluer la fièvre", "1. Évaluer la fièvre › Durée", "2. Conseils");
        assertThat(chunks).extracting(ProtocolChunker.Chunk::content).containsExactly(
                "Texte d'introduction.", "Prendre la température.", "Plus de sept jours : référer.",
                "Faire boire davantage.");
    }

    @Test
    void skipsHeadingsWithoutText() {
        List<ProtocolChunker.Chunk> chunks = chunker.split("""
                # Titre
                ## Section vide
                ## Section remplie
                Contenu.
                """);

        assertThat(chunks).extracting(ProtocolChunker.Chunk::section).containsExactly("Section remplie");
    }

    @Test
    void cutsLongSectionsOnParagraphsWithoutExceedingTheLimit() {
        String paragraph = "Phrase de test assez longue pour remplir un passage. ".repeat(3).strip();
        String content = "## Longue section\n\n" + String.join("\n\n", List.of(
                paragraph, paragraph, paragraph, paragraph, paragraph));

        List<ProtocolChunker.Chunk> chunks = chunker.split(content);

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks).allSatisfy(chunk -> {
            assertThat(chunk.section()).isEqualTo("Longue section");
            assertThat(chunk.content().length()).isLessThanOrEqualTo(400);
        });
        assertThat(String.join(" ", chunks.stream().map(ProtocolChunker.Chunk::content).toList()))
                .contains(paragraph);
    }

    @Test
    void cutsAParagraphLongerThanTheLimitOnSentences() {
        String sentence = "Une phrase de quarante caractères environ. ";
        String content = "## Bloc\n\n" + sentence.repeat(30);

        List<ProtocolChunker.Chunk> chunks = chunker.split(content);

        assertThat(chunks).hasSizeGreaterThan(1)
                .allSatisfy(chunk -> assertThat(chunk.content().length()).isLessThanOrEqualTo(400));
    }

    @Test
    void handlesPlainTextWithoutHeadings() {
        List<ProtocolChunker.Chunk> chunks = chunker.split("Premier paragraphe.\n\nSecond paragraphe.");

        assertThat(chunks).singleElement().satisfies(chunk -> {
            assertThat(chunk.section()).isEqualTo("Texte");
            assertThat(chunk.content()).isEqualTo("Premier paragraphe.\n\nSecond paragraphe.");
        });
    }

    @Test
    void returnsNothingForBlankContent() {
        assertThat(chunker.split("  \n\n # Titre seul \n")).isEmpty();
    }
}
