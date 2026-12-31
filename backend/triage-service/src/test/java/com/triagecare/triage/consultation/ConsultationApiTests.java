package com.triagecare.triage.consultation;

import static com.triagecare.triage.TestApi.assertProblem;
import static com.triagecare.triage.TestApi.json;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.DocumentContext;
import com.triagecare.triage.IntegrationTest;
import com.triagecare.triage.TestApi;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@IntegrationTest
class ConsultationApiTests {

    private static final String DISCLAIMER = "Aide à la décision · sous réserve d’avis médical";

    @Autowired
    private MockMvcTester mvc;

    private TestApi api;

    @BeforeEach
    void setUp() {
        api = new TestApi(mvc);
    }

    @Test
    void createsDraftConsultation() {
        String patientId = api.createPatientAged(2);

        MvcTestResult result = api.post("/api/consultations", """
                {"patientId": "%s", "reason": "Fièvre depuis deux jours", "onsetDays": 2,
                 "vitals": {"temperatureC": 38.6, "heartRate": 120, "respiratoryRate": 32, "spo2": 97},
                 "symptoms": [{"code": "FEVER", "severity": "MODERATE"}, {"code": "COUGH"}]}
                """.formatted(patientId));

        assertThat(result).hasStatus(HttpStatus.CREATED);
        DocumentContext body = json(result);
        String id = body.read("$.id");
        assertThat(result.getResponse().getHeader("Location")).isEqualTo("/api/consultations/" + id);
        assertThat(body.read("$.status", String.class)).isEqualTo("BROUILLON");
        assertThat(body.read("$.urgentReferral", Boolean.class)).isFalse();
        assertThat(body.read("$.dangerAlerts", List.class)).isEmpty();
        assertThat(body.read("$.patient.id", String.class)).isEqualTo(patientId);
        assertThat(body.read("$.patient.code", String.class)).matches("P-\\d{6}");
        assertThat(body.read("$.patient.ageInMonths", Integer.class)).isEqualTo(24);
        assertThat(body.read("$.reason", String.class)).isEqualTo("Fièvre depuis deux jours");
        assertThat(body.read("$.onsetDays", Integer.class)).isEqualTo(2);
        assertThat(body.read("$.vitals.temperatureC", Double.class)).isEqualTo(38.6);
        assertThat(body.read("$.vitals.spo2", Integer.class)).isEqualTo(97);
        assertThat(body.read("$.vitals.systolicBp", Integer.class)).isNull();
        assertThat(body.read("$.symptoms[0].code", String.class)).isEqualTo("FEVER");
        assertThat(body.read("$.symptoms[0].label", String.class)).isEqualTo("Fièvre");
        assertThat(body.read("$.symptoms[0].category", String.class)).isEqualTo("GENERAL");
        assertThat(body.read("$.symptoms[0].severity", String.class)).isEqualTo("MODERATE");
        assertThat(body.read("$.symptoms[1].code", String.class)).isEqualTo("COUGH");
        assertThat(body.read("$.evaluatedAt", String.class)).isNull();
        assertThat(body.read("$.disclaimer", String.class)).isEqualTo(DISCLAIMER);
    }

    @Test
    void evaluationRaisesPcimeAlertForChildWithDangerSign() {
        String patientId = api.createPatientAged(2);
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Convulsions ce matin",
                 "symptoms": [{"code": "FEVER"}, {"code": "CONVULSIONS", "severity": "SEVERE"}]}
                """.formatted(patientId));

        MvcTestResult result = api.post("/api/consultations/" + id + "/evaluate");

        assertThat(result).hasStatusOk();
        DocumentContext body = json(result);
        assertThat(body.read("$.status", String.class)).isEqualTo("EN_ATTENTE_VALIDATION");
        assertThat(body.read("$.urgentReferral", Boolean.class)).isTrue();
        assertThat(body.read("$.dangerAlerts[*].ruleId", List.class)).containsExactly("PCIME-SG-03");
        assertThat(body.read("$.dangerAlerts[0].ruleVersion", String.class)).isEqualTo("1");
        assertThat(body.read("$.dangerAlerts[0].message", String.class))
                .isEqualTo("Signe général de danger (PCIME) : convulsions");
        assertThat(body.read("$.evaluatedAt", String.class)).isNotBlank();
    }

    @Test
    void alertsArePersistedWithTheConsultation() {
        String patientId = api.createPatientAged(1);
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Ne tète plus",
                 "symptoms": [{"code": "UNABLE_TO_DRINK_OR_BREASTFEED"}]}
                """.formatted(patientId));
        DocumentContext evaluated = json(api.post("/api/consultations/" + id + "/evaluate"));

        MvcTestResult result = api.get("/api/consultations/" + id);

        assertThat(result).hasStatusOk();
        DocumentContext body = json(result);
        assertThat(body.read("$.status", String.class)).isEqualTo("EN_ATTENTE_VALIDATION");
        assertThat(body.read("$.urgentReferral", Boolean.class)).isTrue();
        assertThat(body.read("$.dangerAlerts[*].ruleId", List.class)).containsExactly("PCIME-SG-01");
        assertThat(body.read("$.dangerAlerts[0].createdAt", String.class))
                .isEqualTo(evaluated.read("$.dangerAlerts[0].createdAt", String.class));
        assertThat(body.read("$.evaluatedAt", String.class)).isEqualTo(evaluated.read("$.evaluatedAt", String.class));
        assertThat(body.read("$.createdAt", String.class)).isEqualTo(evaluated.read("$.createdAt", String.class));
    }

    @Test
    void evaluationRaisesConfiguredVitalThresholdAlert() {
        String patientId = api.createPatientAged(30);
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Essoufflement",
                 "vitals": {"spo2": 88}, "symptoms": [{"code": "DIFFICULT_BREATHING"}]}
                """.formatted(patientId));

        DocumentContext body = json(api.post("/api/consultations/" + id + "/evaluate"));

        assertThat(body.read("$.urgentReferral", Boolean.class)).isTrue();
        assertThat(body.read("$.dangerAlerts[*].ruleId", List.class)).containsExactly("CONST-SPO2-BAS");
        assertThat(body.read("$.dangerAlerts[0].message", String.class)).endsWith("mesure : 88 %");
    }

    @Test
    void listsEveryAlertInRuleOrder() {
        String patientId = api.createPatientAged(3);
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Enfant très somnolent",
                 "vitals": {"spo2": 85},
                 "symptoms": [{"code": "LETHARGIC_OR_UNCONSCIOUS"}, {"code": "CONVULSIONS"}]}
                """.formatted(patientId));

        DocumentContext body = json(api.post("/api/consultations/" + id + "/evaluate"));

        assertThat(body.read("$.dangerAlerts[*].ruleId", List.class))
                .containsExactly("PCIME-SG-03", "PCIME-SG-04", "CONST-SPO2-BAS");
    }

    @Test
    void evaluationWithoutDangerSignRaisesNoAlert() {
        String patientId = api.createPatientAged(4);
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Rhume", "vitals": {"temperatureC": 37.4, "spo2": 98},
                 "symptoms": [{"code": "RUNNY_NOSE", "severity": "MILD"}]}
                """.formatted(patientId));

        DocumentContext body = json(api.post("/api/consultations/" + id + "/evaluate"));

        assertThat(body.read("$.status", String.class)).isEqualTo("EN_ATTENTE_VALIDATION");
        assertThat(body.read("$.urgentReferral", Boolean.class)).isFalse();
        assertThat(body.read("$.dangerAlerts", List.class)).isEmpty();
    }

    @Test
    void consultationCanOnlyBeEvaluatedOnce() {
        String patientId = api.createPatientAged(5);
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Contrôle"}
                """.formatted(patientId));
        api.post("/api/consultations/" + id + "/evaluate");

        assertProblem(api.post("/api/consultations/" + id + "/evaluate"),
                HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION");
    }

    @Test
    void rejectsConsultationForUnknownPatient() {
        assertProblem(api.post("/api/consultations", """
                {"patientId": "%s", "reason": "Fièvre"}
                """.formatted(UUID.randomUUID())), HttpStatus.NOT_FOUND, "PATIENT_NOT_FOUND");
    }

    @Test
    void otherSymptomRequiresADescription() {
        String patientId = api.createPatientAged(6);

        assertProblem(api.post("/api/consultations", """
                {"patientId": "%s", "reason": "Gêne", "symptoms": [{"code": "OTHER", "freeText": "  "}]}
                """.formatted(patientId)), HttpStatus.BAD_REQUEST, "OTHER_SYMPTOM_REQUIRES_DETAIL");

        MvcTestResult accepted = api.post("/api/consultations", """
                {"patientId": "%s", "reason": "Gêne", "symptoms": [{"code": "OTHER", "freeText": "Hoquet"}]}
                """.formatted(patientId));
        assertThat(accepted).hasStatus(HttpStatus.CREATED);
        assertThat(json(accepted).read("$.symptoms[0].freeText", String.class)).isEqualTo("Hoquet");
    }

    @Test
    void rejectsOutOfRangeVitalSigns() {
        String patientId = api.createPatientAged(7);

        DocumentContext body = assertProblem(api.post("/api/consultations", """
                {"patientId": "%s", "reason": "Saisie erronée",
                 "vitals": {"temperatureC": 52, "spo2": 101, "heartRate": 5, "glucoseGPerL": 0.01}}
                """.formatted(patientId)), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");

        List<String> fields = body.read("$.errors[*].field");
        assertThat(fields).contains("vitals.temperatureC", "vitals.spo2", "vitals.heartRate", "vitals.glucoseGPerL");
    }

    @Test
    void rejectsDiastolicPressureAboveSystolic() {
        String patientId = api.createPatientAged(40);

        assertProblem(api.post("/api/consultations", """
                {"patientId": "%s", "reason": "Céphalées", "vitals": {"systolicBp": 80, "diastolicBp": 120}}
                """.formatted(patientId)), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
    }

    @Test
    void rejectsDuplicateSymptom() {
        String patientId = api.createPatientAged(8);

        assertProblem(api.post("/api/consultations", """
                {"patientId": "%s", "reason": "Toux", "symptoms": [{"code": "COUGH"}, {"code": "COUGH"}]}
                """.formatted(patientId)), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
    }

    @Test
    void requiresPatientAndReason() {
        DocumentContext body = assertProblem(api.post("/api/consultations", """
                {"reason": "   "}
                """), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");

        List<String> fields = body.read("$.errors[*].field");
        assertThat(fields).contains("patientId", "reason");
    }

    @Test
    void returnsNotFoundForUnknownConsultation() {
        String unknown = "/api/consultations/" + UUID.randomUUID();

        assertProblem(api.get(unknown), HttpStatus.NOT_FOUND, "CONSULTATION_NOT_FOUND");
        assertProblem(api.post(unknown + "/evaluate"), HttpStatus.NOT_FOUND, "CONSULTATION_NOT_FOUND");
    }

    @Test
    void requiresHumanValidationBeforeAConsultationIsClosed() {
        String patientId = api.createPatientAged(8);
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Contrôle"}
                """.formatted(patientId));
        api.post("/api/consultations/" + id + "/evaluate");

        DocumentContext body = json(api.post("/api/consultations/" + id + "/validate",
                """
                {"actor":"Dr. Démo"}
                """));

        assertThat(body.read("$.status", String.class)).isEqualTo("VALIDEE");
        assertThat(body.read("$.validatedBy", String.class)).isEqualTo("Dr. Démo");
        assertThat(body.read("$.validatedAt", String.class)).isNotBlank();

        DocumentContext audit = json(api.get("/api/audit-events/consultation/" + id));
        assertThat(audit.read("$[*].action", List.class))
                .contains("CONSULTATION_VALIDATED", "CONSULTATION_CREATED");
    }

    @Test
    void cannotValidateAnUrgentConsultationAsSurPlace() {
        String patientId = api.createPatientAged(3);
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Convulsions", "symptoms":[{"code":"CONVULSIONS","severity":"SEVERE"}]}
                """.formatted(patientId));
        api.post("/api/consultations/" + id + "/evaluate");

        assertProblem(api.post("/api/consultations/" + id + "/validate",
                        """
                        {"actor":"Dr. Démo"}
                        """),
                HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION");
    }

    @Test
    void recordsUrgentReferralAndMedicalReview() {
        String patientId = api.createPatientAged(3);
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Convulsions", "symptoms":[{"code":"CONVULSIONS","severity":"SEVERE"}]}
                """.formatted(patientId));
        api.post("/api/consultations/" + id + "/evaluate");

        DocumentContext referred = json(api.post("/api/consultations/" + id + "/refer-urgently",
                """
                {"actor":"Dr. Urgence"}
                """));
        assertThat(referred.read("$.status", String.class)).isEqualTo("REFEREE_URGENCE");
        assertThat(referred.read("$.validatedBy", String.class)).isEqualTo("Dr. Urgence");

        DocumentContext reviewed = json(api.post("/api/consultations/" + id + "/review",
                """
                {"actor":"Dr. Relecteur","note":"Évolution surveillée"}
                """));
        assertThat(reviewed.read("$.status", String.class)).isEqualTo("REVUE");
        assertThat(reviewed.read("$.reviewNote", String.class)).isEqualTo("Évolution surveillée");
        assertThat(reviewed.read("$.reviewedBy", String.class)).isEqualTo("Dr. Relecteur");
    }

    @Test
    void cannotValidateADraftConsultation() {
        String patientId = api.createPatientAged(10);
        String id = api.createConsultation("""
                {"patientId": "%s", "reason": "Contrôle"}
                """.formatted(patientId));

        assertProblem(api.post("/api/consultations/" + id + "/validate",
                        """
                        {"actor":"Dr. Démo"}
                        """),
                HttpStatus.CONFLICT, "INVALID_STATUS_TRANSITION");
    }
}
