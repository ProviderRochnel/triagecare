package com.triagecare.ai.suggestion;

import static org.assertj.core.api.Assertions.assertThat;

import com.triagecare.ai.common.MedicalDisclaimer;
import com.triagecare.ai.protocol.RetrievedPassage;
import java.util.List;
import org.junit.jupiter.api.Test;

class SuggestionValidatorTest {

    private static final List<RetrievedPassage> PASSAGES = List.of(
            new RetrievedPassage("Fièvre chez l'enfant", "v1", "3. Paludisme", "Si le TDR est positif...", 0.82),
            new RetrievedPassage("Fièvre chez l'enfant", "v1", "6. Conduite à tenir", "Faire boire...", 0.74));

    private final SuggestionValidator validator = new SuggestionValidator();

    @Test
    void acceptsASourcedSuggestionAndNormalisesItsSources() {
        SuggestionValidator.Outcome outcome = validator.validate("""
                {"hypotheses": [{"pathologie": "Paludisme simple", "arguments": ["Fièvre", "Zone d'endémie"],
                                 "elements_a_rechercher": ["Résultat du TDR"]}],
                 "conduite_a_tenir": ["Réaliser un TDR", "Traiter selon le protocole national si le TDR est positif"],
                 "orientation": "SUR_PLACE",
                 "sources": [{"document": "fièvre chez l'enfant", "section": " 3.  Paludisme "},
                             {"document": "Fièvre chez l'enfant", "section": "3. Paludisme"}],
                 "avertissement": "Texte inventé par le modèle"}
                """, PASSAGES, false);

        assertThat(outcome.status()).isEqualTo(SuggestionStatus.SUGGESTED);
        assertThat(outcome.message()).isNull();
        Suggestion suggestion = outcome.suggestion();
        assertThat(suggestion.hypotheses()).singleElement().satisfies(hypothesis -> {
            assertThat(hypothesis.pathologie()).isEqualTo("Paludisme simple");
            assertThat(hypothesis.arguments()).containsExactly("Fièvre", "Zone d'endémie");
            assertThat(hypothesis.elementsARechercher()).containsExactly("Résultat du TDR");
        });
        assertThat(suggestion.conduiteATenir()).hasSize(2);
        assertThat(suggestion.orientation()).isEqualTo(Orientation.SUR_PLACE);
        assertThat(suggestion.sources()).containsExactly(new Suggestion.Source("Fièvre chez l'enfant", "3. Paludisme", "v1"));
        assertThat(suggestion.avertissement()).isEqualTo(MedicalDisclaimer.TEXT);
    }

    @Test
    void answerWithoutSourceMeansInsufficientInformation() {
        SuggestionValidator.Outcome outcome = validator.validate("""
                {"hypotheses": [{"pathologie": "Paludisme", "arguments": [], "elements_a_rechercher": []}],
                 "conduite_a_tenir": ["TDR"], "orientation": "SUR_PLACE", "sources": []}
                """, PASSAGES, false);

        assertThat(outcome.status()).isEqualTo(SuggestionStatus.INSUFFICIENT_INFORMATION);
        assertThat(outcome.suggestion()).isNull();
        assertThat(outcome.message()).startsWith("Information insuffisante");
    }

    @Test
    void answerWithoutHypothesisMeansInsufficientInformation() {
        SuggestionValidator.Outcome outcome = validator.validate("""
                {"hypotheses": [], "conduite_a_tenir": [], "orientation": "SUR_PLACE",
                 "sources": [{"document": "Fièvre chez l'enfant", "section": "3. Paludisme"}]}
                """, PASSAGES, false);

        assertThat(outcome.status()).isEqualTo(SuggestionStatus.INSUFFICIENT_INFORMATION);
    }

    @Test
    void rejectsASourceThatWasNotProvided() {
        SuggestionValidator.Outcome outcome = validator.validate(validAnswer("""
                [{"document": "Guide inventé", "section": "Chapitre 9"}]"""), PASSAGES, false);

        assertThat(outcome.status()).isEqualTo(SuggestionStatus.REJECTED);
        assertThat(outcome.suggestion()).isNull();
        assertThat(outcome.message()).contains("source");
    }

    @Test
    void rejectsAnyDosage() {
        SuggestionValidator.Outcome inConduct = validator.validate("""
                {"hypotheses": [{"pathologie": "Paludisme", "arguments": ["Fièvre"], "elements_a_rechercher": []}],
                 "conduite_a_tenir": ["Artésunate 2,4 mg/kg"], "orientation": "SUR_PLACE",
                 "sources": [{"document": "Fièvre chez l'enfant", "section": "3. Paludisme"}]}
                """, PASSAGES, false);
        SuggestionValidator.Outcome inArguments = validator.validate("""
                {"hypotheses": [{"pathologie": "Paludisme", "arguments": ["A reçu 500 mg de paracétamol"],
                                 "elements_a_rechercher": []}],
                 "conduite_a_tenir": ["TDR"], "orientation": "SUR_PLACE",
                 "sources": [{"document": "Fièvre chez l'enfant", "section": "3. Paludisme"}]}
                """, PASSAGES, false);

        assertThat(inConduct.status()).isEqualTo(SuggestionStatus.REJECTED);
        assertThat(inConduct.message()).contains("posologie");
        assertThat(inArguments.status()).isEqualTo(SuggestionStatus.REJECTED);
    }

    @Test
    void rejectsAnAnswerThatIsNotTheExpectedJson() {
        assertThat(validator.validate("Je pense qu'il s'agit d'un paludisme.", PASSAGES, false).status())
                .isEqualTo(SuggestionStatus.REJECTED);
        assertThat(validator.validate("", PASSAGES, false).status()).isEqualTo(SuggestionStatus.REJECTED);
        assertThat(validator.validate(validAnswer(sourceOk()).replace("SUR_PLACE", "DOMICILE"), PASSAGES, false)
                .status()).isEqualTo(SuggestionStatus.REJECTED);
    }

    @Test
    void rejectsAnAnswerWithoutOrientationOrWithAnEmptyHypothesis() {
        assertThat(validator.validate(validAnswer(sourceOk()).replace("\"orientation\": \"SUR_PLACE\",", ""),
                PASSAGES, false).status()).isEqualTo(SuggestionStatus.REJECTED);
        assertThat(validator.validate(validAnswer(sourceOk()).replace("\"Paludisme\"", "\" \""), PASSAGES, false)
                .status()).isEqualTo(SuggestionStatus.REJECTED);
    }

    @Test
    void acceptsAnAnswerWrappedInAMarkdownCodeBlock() {
        String wrapped = "```json\n" + validAnswer(sourceOk()) + "\n```";

        assertThat(validator.validate(wrapped, PASSAGES, false).status()).isEqualTo(SuggestionStatus.SUGGESTED);
    }

    @Test
    void raisesOrientationToUrgenceWhenADangerAlertWasRaised() {
        SuggestionValidator.Outcome outcome = validator.validate(validAnswer(sourceOk()), PASSAGES, true);

        assertThat(outcome.status()).isEqualTo(SuggestionStatus.SUGGESTED);
        assertThat(outcome.suggestion().orientation()).isEqualTo(Orientation.URGENCE);
        assertThat(outcome.message()).contains("URGENCE");
    }

    private static String sourceOk() {
        return """
                [{"document": "Fièvre chez l'enfant", "section": "3. Paludisme"}]""";
    }

    private static String validAnswer(String sources) {
        return """
                {"hypotheses": [{"pathologie": "Paludisme", "arguments": ["Fièvre"], "elements_a_rechercher": ["TDR"]}],
                 "conduite_a_tenir": ["Réaliser un TDR"],
                 "orientation": "SUR_PLACE",
                 "sources": %s}
                """.formatted(sources);
    }
}
