package com.triagecare.triage.suggestion;

import static com.triagecare.triage.TestApi.assertProblem;
import static com.triagecare.triage.TestApi.json;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.DocumentContext;
import com.triagecare.triage.IntegrationTest;
import com.triagecare.triage.ScriptedSuggestionClient;
import com.triagecare.triage.TestApi;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import tools.jackson.databind.json.JsonMapper;

@IntegrationTest
class AiSuggestionApiTests {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private ScriptedSuggestionClient ai;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private JdbcClient jdbc;

    private TestApi api;

    @BeforeEach
    void setUp() {
        api = new TestApi(mvc);
        ai.reset();
    }

    @AfterEach
    void tearDown() {
        ai.reset();
    }

    @Test
    void evaluationStoresAndReturnsTheSourcedSuggestionAfterTheAlerts() {
        ai.answer(ScriptedSuggestionClient.sourced(Orientation.SUR_PLACE));
        String id = childWithFever();

        MvcTestResult result = api.post("/api/consultations/" + id + "/evaluate");

        assertThat(result).hasStatusOk();
        DocumentContext body = json(result);
        assertThat(body.read("$.status", String.class)).isEqualTo("EN_ATTENTE_VALIDATION");
        assertThat(body.read("$.aiSuggestion.status", String.class)).isEqualTo("SUGGESTED");
        assertThat(body.read("$.aiSuggestion.orientation", String.class)).isEqualTo("SUR_PLACE");
        assertThat(body.read("$.aiSuggestion.hypotheses[0].pathologie", String.class)).isEqualTo("Paludisme simple");
        assertThat(body.read("$.aiSuggestion.hypotheses[0].elements_a_rechercher[0]", String.class))
                .isEqualTo("Résultat du TDR");
        assertThat(body.read("$.aiSuggestion.conduite_a_tenir", List.class)).hasSize(2);
        assertThat(body.read("$.aiSuggestion.sources[0].document", String.class)).isEqualTo("Fièvre chez l'enfant");
        assertThat(body.read("$.aiSuggestion.sources[0].version", String.class)).isEqualTo("2026.12-demo");
        assertThat(body.read("$.aiSuggestion.model", String.class)).isEqualTo(ScriptedSuggestionClient.MODEL);
        assertThat(body.read("$.aiSuggestion.promptVersion", String.class)).isEqualTo("suggestion-v1");
        assertThat(body.read("$.aiSuggestion.createdAt", String.class)).isNotBlank();

        // RG-01 : l'indicateur d'urgence et les alertes précèdent la suggestion dans la réponse.
        String raw = body.jsonString();
        assertThat(raw.indexOf("\"urgentReferral\"")).isLessThan(raw.indexOf("\"aiSuggestion\""));
        assertThat(raw.indexOf("\"dangerAlerts\"")).isLessThan(raw.indexOf("\"aiSuggestion\""));

        // RG-06 : la suggestion est enregistrée avec les passages consultés.
        DocumentContext reread = json(api.get("/api/consultations/" + id));
        assertThat(reread.read("$.aiSuggestion.status", String.class)).isEqualTo("SUGGESTED");
        assertThat(reread.read("$.aiSuggestion.createdAt", String.class))
                .isEqualTo(body.read("$.aiSuggestion.createdAt", String.class));
        assertThat(jdbc.sql("SELECT passages -> 0 ->> 'document' FROM ai_suggestion WHERE consultation_id = ?")
                .param(UUID.fromString(id)).query(String.class).single())
                .isEqualTo("Fièvre chez l'enfant");
    }

    @Test
    void onlyNonIdentifyingClinicalDataIsSentToTheAi() {
        MvcTestResult patient = api.post("/api/patients", """
                {"ageYears": 3, "sex": "MALE", "weightKg": 14.2,
                 "medicalHistory": "Asthme, suivi par le Dr Martin", "allergies": "Pénicilline"}
                """);
        String patientId = json(patient).read("$.id");
        String patientCode = json(patient).read("$.code");
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Amené par Jean Dupont, 12 rue des Lilas", "onsetDays": 2,
                 "vitals": {"temperatureC": 38.6, "spo2": 97},
                 "symptoms": [{"code": "FEVER", "severity": "MODERATE"},
                              {"code": "OTHER", "freeText": "Appeler la mère au 06 00 00 00 00"}]}
                """.formatted(patientId));

        assertThat(api.post("/api/consultations/" + id + "/evaluate")).hasStatusOk();

        assertThat(ai.requests()).singleElement().satisfies(summary -> {
            assertThat(summary.ageInMonths()).isEqualTo(36);
            assertThat(summary.sex()).isEqualTo("MALE");
            assertThat(summary.onsetDays()).isEqualTo(2);
            assertThat(summary.symptoms()).extracting(ClinicalSummary.Symptom::code).containsExactly("FEVER", "OTHER");
            String sent = jsonMapper.writeValueAsString(summary);
            assertThat(sent).contains("\"temperatureC\":38.6", "\"severity\":\"MODERATE\"");
            assertThat(sent).doesNotContain("Dupont", "Lilas", "06 00 00 00 00", "Martin", "Pénicilline", "14.2",
                    patientCode, patientId, id, "reason", "freeText", "medicalHistory", "allergies", "weight");
        });
    }

    @Test
    void anAiOutageNeitherBlocksNorHidesTheDangerAlerts() {
        ai.fail();
        String id = childWithConvulsions();

        MvcTestResult result = api.post("/api/consultations/" + id + "/evaluate");

        assertThat(result).hasStatusOk();
        DocumentContext body = json(result);
        assertThat(body.read("$.status", String.class)).isEqualTo("EN_ATTENTE_VALIDATION");
        assertThat(body.read("$.urgentReferral", Boolean.class)).isTrue();
        assertThat(body.read("$.dangerAlerts[*].ruleId", List.class)).containsExactly("PCIME-SG-03");
        assertThat(body.read("$.aiSuggestion.status", String.class)).isEqualTo("UNAVAILABLE");
        assertThat(body.read("$.aiSuggestion.message", String.class)).contains("alertes de danger restent valables");
        assertThat(body.read("$.aiSuggestion.hypotheses", List.class)).isEmpty();
        assertThat(body.read("$.aiSuggestion.sources", List.class)).isEmpty();
        assertThat(body.read("$.aiSuggestion.orientation", String.class)).isNull();
    }

    @Test
    void aDangerAlertKeepsTheOrientationAtUrgentWhateverTheAiSays() {
        ai.answer(ScriptedSuggestionClient.sourced(Orientation.SUR_PLACE));
        String id = childWithConvulsions();

        DocumentContext body = json(api.post("/api/consultations/" + id + "/evaluate"));

        assertThat(body.read("$.aiSuggestion.status", String.class)).isEqualTo("SUGGESTED");
        assertThat(body.read("$.aiSuggestion.orientation", String.class)).isEqualTo("URGENCE");
        assertThat(body.read("$.aiSuggestion.message", String.class)).startsWith("Orientation relevée à URGENCE");
        assertThat(ai.requests()).singleElement().satisfies(summary -> assertThat(summary.dangerAlerts())
                .extracting(ClinicalSummary.Alert::ruleId).containsExactly("PCIME-SG-03"));
    }

    @Test
    void aSuggestionWithoutSourceIsRejected() {
        ai.answer(ScriptedSuggestionClient.sourced(Orientation.REFERER, List.of()));
        String id = childWithFever();

        DocumentContext body = json(api.post("/api/consultations/" + id + "/evaluate"));

        assertThat(body.read("$.aiSuggestion.status", String.class)).isEqualTo("REJECTED");
        assertThat(body.read("$.aiSuggestion.message", String.class)).startsWith("Suggestion écartée");
        assertThat(body.read("$.aiSuggestion.hypotheses", List.class)).isEmpty();
        assertThat(body.read("$.aiSuggestion.orientation", String.class)).isNull();
    }

    @Test
    void insufficientInformationIsShownAsSuch() {
        String id = childWithFever();

        DocumentContext body = json(api.post("/api/consultations/" + id + "/evaluate"));

        assertThat(body.read("$.aiSuggestion.status", String.class)).isEqualTo("INSUFFICIENT_INFORMATION");
        assertThat(body.read("$.aiSuggestion.message", String.class)).startsWith("Information insuffisante");
        assertThat(body.read("$.aiSuggestion.sources", List.class)).isEmpty();
    }

    @Test
    void aNewSuggestionCanBeRequestedAfterAnOutage() {
        ai.fail();
        String id = childWithFever();
        assertThat(json(api.post("/api/consultations/" + id + "/evaluate")).read("$.aiSuggestion.status", String.class))
                .isEqualTo("UNAVAILABLE");

        ai.answer(ScriptedSuggestionClient.sourced(Orientation.SUR_PLACE));
        MvcTestResult result = api.post("/api/consultations/" + id + "/suggestions");

        assertThat(result).hasStatusOk();
        assertThat(json(result).read("$.aiSuggestion.status", String.class)).isEqualTo("SUGGESTED");
        assertThat(json(result).read("$.status", String.class)).isEqualTo("EN_ATTENTE_VALIDATION");
        // Les deux demandes restent tracées.
        assertThat(jdbc.sql("SELECT status FROM ai_suggestion WHERE consultation_id = ? ORDER BY created_at")
                .param(UUID.fromString(id)).query(String.class).list())
                .containsExactly("UNAVAILABLE", "SUGGESTED");
    }

    @Test
    void aSuggestionRequiresAnEvaluatedConsultation() {
        String id = childWithFever();

        assertThat(json(api.get("/api/consultations/" + id)).read("$.aiSuggestion", Object.class)).isNull();
        assertProblem(api.post("/api/consultations/" + id + "/suggestions"),
                HttpStatus.CONFLICT, "SUGGESTION_NOT_ALLOWED");
        assertProblem(api.post("/api/consultations/" + UUID.randomUUID() + "/suggestions"),
                HttpStatus.NOT_FOUND, "CONSULTATION_NOT_FOUND");
        assertThat(ai.requests()).isEmpty();
    }

    private String childWithFever() {
        String patientId = api.createPatientAged(2);
        return api.createConsultation("""
                {"patientId": "%s", "reason": "Fièvre depuis deux jours", "onsetDays": 2,
                 "vitals": {"temperatureC": 38.6, "respiratoryRate": 32, "spo2": 97},
                 "symptoms": [{"code": "FEVER", "severity": "MODERATE"}, {"code": "COUGH"}]}
                """.formatted(patientId));
    }

    private String childWithConvulsions() {
        String patientId = api.createPatientAged(2);
        return api.createConsultation("""
                {"patientId": "%s", "reason": "Convulsions ce matin",
                 "symptoms": [{"code": "FEVER"}, {"code": "CONVULSIONS", "severity": "SEVERE"}]}
                """.formatted(patientId));
    }
}
