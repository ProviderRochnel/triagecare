package com.triagecare.ai.suggestion;

import static com.triagecare.ai.TestApi.assertProblem;
import static com.triagecare.ai.TestApi.json;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.DocumentContext;
import com.triagecare.ai.AiIntegrationTest;
import com.triagecare.ai.ScriptedChatModel;
import com.triagecare.ai.TestApi;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@AiIntegrationTest
class SuggestionApiTests {

    private static final String CHILD_WITH_FEVER = """
            {"ageInMonths": 24, "sex": "MALE", "onsetDays": 2,
             "vitals": {"temperatureC": 38.6, "respiratoryRate": 32, "spo2": 97},
             "symptoms": [{"code": "FEVER", "label": "Fièvre", "severity": "MODERATE"},
                          {"code": "COUGH", "label": "Toux"}],
             "dangerAlerts": []}
            """;

    private static final String SOURCED_ANSWER = """
            {"hypotheses": [{"pathologie": "Paludisme simple", "arguments": ["Fièvre depuis 2 jours"],
                             "elements_a_rechercher": ["Résultat du TDR"]}],
             "conduite_a_tenir": ["Réaliser un TDR", "Traiter selon le protocole national si le TDR est positif"],
             "orientation": "%s",
             "sources": [{"document": "%%document%%", "section": "%%section%%"}],
             "avertissement": "Aide à la décision"}
            """;

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private ScriptedChatModel llm;

    private TestApi api;

    @BeforeEach
    void setUp() {
        api = new TestApi(mvc);
    }

    @Test
    void returnsASourcedSuggestionWithItsTraceability() {
        llm.answerCitingFirstPassage(SOURCED_ANSWER.formatted("SUR_PLACE"));

        MvcTestResult result = api.post("/internal/suggestions", CHILD_WITH_FEVER);

        assertThat(result).hasStatusOk();
        DocumentContext body = json(result);
        assertThat(body.read("$.status", String.class)).isEqualTo("SUGGESTED");
        assertThat(body.read("$.suggestion.hypotheses[0].pathologie", String.class)).isEqualTo("Paludisme simple");
        assertThat(body.read("$.suggestion.hypotheses[0].elements_a_rechercher[0]", String.class))
                .isEqualTo("Résultat du TDR");
        assertThat(body.read("$.suggestion.conduite_a_tenir", List.class)).hasSize(2);
        assertThat(body.read("$.suggestion.orientation", String.class)).isEqualTo("SUR_PLACE");
        assertThat(body.read("$.suggestion.sources[0].version", String.class)).isEqualTo("2026.12-demo.2");
        assertThat(body.read("$.suggestion.avertissement", String.class))
                .isEqualTo("Aide à la décision · sous réserve d’avis médical");
        assertThat(body.read("$.model", String.class)).isEqualTo(ScriptedChatModel.MODEL_NAME);
        assertThat(body.read("$.promptVersion", String.class)).isEqualTo("suggestion-v1");
        assertThat(body.read("$.passages", List.class)).isNotEmpty().hasSizeLessThanOrEqualTo(8);
        // Fièvre et toux : chaque plainte trouve son protocole.
        assertThat(body.read("$.passages[*].document", List.class)).contains(
                "Fièvre chez l'enfant de 2 mois à 5 ans",
                "Toux ou difficultés respiratoires chez l'enfant de 2 mois à 5 ans");
        assertThat(body.read("$.generatedAt", String.class)).isNotBlank();
    }

    @Test
    void sendsOnlyNonIdentifyingClinicalDataToTheLlm() {
        llm.answerCitingFirstPassage(SOURCED_ANSWER.formatted("SUR_PLACE"));

        MvcTestResult result = api.post("/internal/suggestions", """
                {"patientId": "7f0c9d3e-1111-2222-3333-444455556666", "patientCode": "P-000123",
                 "name": "Jean Dupont", "reason": "Jean Dupont, 12 rue des Lilas",
                 "ageInMonths": 24, "sex": "MALE",
                 "vitals": {"temperatureC": 38.6},
                 "symptoms": [{"code": "FEVER", "label": "Fièvre", "freeText": "Appeler Jean au 06 00 00 00 00"}],
                 "dangerAlerts": []}
                """);

        assertThat(result).hasStatusOk();
        assertThat(llm.prompts()).singleElement().satisfies(prompt -> {
            String sent = ScriptedChatModel.text(prompt);
            assertThat(sent).contains("2 ans (24 mois)", "masculin", "Fièvre", "température 38,6 °C");
            assertThat(sent).doesNotContain("P-000123", "7f0c9d3e", "Dupont", "Lilas", "06 00 00 00 00");
        });
    }

    @Test
    void answerWithoutSourceGivesInsufficientInformation() {
        llm.answer("""
                {"hypotheses": [], "conduite_a_tenir": [], "orientation": "SUR_PLACE", "sources": []}
                """);

        DocumentContext body = json(api.post("/internal/suggestions", CHILD_WITH_FEVER));

        assertThat(body.read("$.status", String.class)).isEqualTo("INSUFFICIENT_INFORMATION");
        assertThat(body.read("$.message", String.class)).startsWith("Information insuffisante");
        assertThat(body.read("$.suggestion", Object.class)).isNull();
        assertThat(body.read("$.model", String.class)).isEqualTo(ScriptedChatModel.MODEL_NAME);
    }

    @Test
    void answerWithADosageIsRejected() {
        llm.answerCitingFirstPassage(SOURCED_ANSWER.formatted("SUR_PLACE")
                .replace("Réaliser un TDR", "Paracétamol 15 mg/kg toutes les 6 heures"));

        DocumentContext body = json(api.post("/internal/suggestions", CHILD_WITH_FEVER));

        assertThat(body.read("$.status", String.class)).isEqualTo("REJECTED");
        assertThat(body.read("$.suggestion", Object.class)).isNull();
        assertThat(body.read("$.message", String.class)).contains("posologie");
    }

    @Test
    void answerCitingAnInventedSourceIsRejected() {
        llm.answer(SOURCED_ANSWER.formatted("SUR_PLACE")
                .replace("%document%", "Manuel inventé").replace("%section%", "Chapitre 12"));

        DocumentContext body = json(api.post("/internal/suggestions", CHILD_WITH_FEVER));

        assertThat(body.read("$.status", String.class)).isEqualTo("REJECTED");
        assertThat(body.read("$.message", String.class)).contains("source");
    }

    @Test
    void aDangerAlertIsPassedOnAndForcesTheUrgentOrientation() {
        llm.answerCitingFirstPassage(SOURCED_ANSWER.formatted("SUR_PLACE"));

        DocumentContext body = json(api.post("/internal/suggestions", """
                {"ageInMonths": 24, "sex": "MALE",
                 "symptoms": [{"code": "CONVULSIONS", "label": "Convulsions"}, {"code": "FEVER", "label": "Fièvre"}],
                 "dangerAlerts": [{"ruleId": "PCIME-SG-03", "message": "Signe général de danger (PCIME) : convulsions"}]}
                """));

        assertThat(body.read("$.status", String.class)).isEqualTo("SUGGESTED");
        assertThat(body.read("$.suggestion.orientation", String.class)).isEqualTo("URGENCE");
        assertThat(body.read("$.message", String.class)).contains("URGENCE");
        assertThat(ScriptedChatModel.text(llm.prompts().getFirst()))
                .contains("Signe général de danger (PCIME) : convulsions [PCIME-SG-03]");
    }

    @Test
    void anUnreachableLlmGivesServiceUnavailable() {
        llm.failWith(new IllegalStateException("délai dépassé"));

        assertProblem(api.post("/internal/suggestions", CHILD_WITH_FEVER),
                HttpStatus.SERVICE_UNAVAILABLE, "AI_UNAVAILABLE");
    }

    @Test
    void rejectsAnIncompleteSummary() {
        DocumentContext body = assertProblem(api.post("/internal/suggestions", """
                {"ageInMonths": -1, "symptoms": [{"code": "FEVER"}]}
                """), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");

        List<String> fields = body.read("$.errors[*].field");
        assertThat(fields).contains("ageInMonths", "sex", "dangerAlerts", "symptoms[0].label");
    }
}
