package com.triagecare.triage.patient;

import static com.triagecare.triage.TestApi.assertProblem;
import static com.triagecare.triage.TestApi.json;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.DocumentContext;
import com.triagecare.triage.IntegrationTest;
import com.triagecare.triage.TestApi;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@IntegrationTest
class PatientApiTests {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private Clock clock;

    private TestApi api;

    @BeforeEach
    void setUp() {
        api = new TestApi(mvc);
    }

    @Test
    void createsPatientFromBirthDate() {
        LocalDate birthDate = LocalDate.now(clock).minusYears(3).minusMonths(2);

        MvcTestResult result = api.post("/api/patients", """
                {"birthDate": "%s", "sex": "FEMALE", "weightKg": 14.5,
                 "medicalHistory": "Drépanocytose", "allergies": "Pénicilline"}
                """.formatted(birthDate));

        assertThat(result).hasStatus(HttpStatus.CREATED);
        DocumentContext body = json(result);
        String id = body.read("$.id");
        assertThat(result.getResponse().getHeader("Location")).isEqualTo("/api/patients/" + id);
        assertThat(body.read("$.code", String.class)).matches("P-\\d{6}");
        assertThat(body.read("$.birthDate", String.class)).isEqualTo(birthDate.toString());
        assertThat(body.read("$.birthDateEstimated", Boolean.class)).isFalse();
        assertThat(body.read("$.ageInMonths", Integer.class)).isEqualTo(38);
        assertThat(body.read("$.sex", String.class)).isEqualTo("FEMALE");
        assertThat(body.read("$.weightKg", Double.class)).isEqualTo(14.5);
        assertThat(body.read("$.medicalHistory", String.class)).isEqualTo("Drépanocytose");
        assertThat(body.read("$.allergies", String.class)).isEqualTo("Pénicilline");
        assertThat(body.read("$.createdAt", String.class)).isNotBlank();
    }

    @Test
    void createsPatientFromDeclaredAge() {
        MvcTestResult result = api.post("/api/patients", """
                {"ageYears": 2, "ageMonths": 6, "sex": "MALE"}
                """);

        assertThat(result).hasStatus(HttpStatus.CREATED);
        DocumentContext body = json(result);
        assertThat(body.read("$.birthDateEstimated", Boolean.class)).isTrue();
        assertThat(body.read("$.ageInMonths", Integer.class)).isEqualTo(30);
        assertThat(body.read("$.birthDate", String.class))
                .isEqualTo(LocalDate.now(clock).minusYears(2).minusMonths(6).toString());
    }

    @Test
    void givesEachPatientAUniqueCode() {
        String first = api.createPatientAged(30);
        String second = api.createPatientAged(30);

        String firstCode = json(api.get("/api/patients/" + first)).read("$.code");
        String secondCode = json(api.get("/api/patients/" + second)).read("$.code");

        assertThat(firstCode).isNotEqualTo(secondCode);
    }

    @Test
    void requiresEitherBirthDateOrDeclaredAge() {
        assertProblem(api.post("/api/patients", """
                {"sex": "FEMALE"}
                """), HttpStatus.BAD_REQUEST, "INVALID_PATIENT_AGE");

        assertProblem(api.post("/api/patients", """
                {"birthDate": "2020-01-01", "ageYears": 6, "sex": "FEMALE"}
                """), HttpStatus.BAD_REQUEST, "INVALID_PATIENT_AGE");
    }

    @Test
    void rejectsBirthDateInTheFuture() {
        LocalDate tomorrow = LocalDate.now(clock).plusDays(1);

        assertProblem(api.post("/api/patients", """
                {"birthDate": "%s", "sex": "FEMALE"}
                """.formatted(tomorrow)), HttpStatus.BAD_REQUEST, "INVALID_PATIENT_AGE");
    }

    @Test
    void rejectsPregnancyForMalePatient() {
        assertProblem(api.post("/api/patients", """
                {"ageYears": 25, "sex": "MALE", "pregnant": true}
                """), HttpStatus.BAD_REQUEST, "PREGNANCY_REQUIRES_FEMALE");
    }

    @Test
    void reportsEachInvalidField() {
        DocumentContext body = assertProblem(api.post("/api/patients", """
                {"ageYears": 200, "ageMonths": 12, "weightKg": -3}
                """), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");

        List<String> fields = body.read("$.errors[*].field");
        assertThat(fields).contains("sex", "ageYears", "ageMonths", "weightKg");
    }

    @Test
    void rejectsUnreadableBody() {
        assertProblem(api.post("/api/patients", """
                {"ageYears": 3, "sex": "INCONNU"}
                """), HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST");

        assertProblem(api.post("/api/patients", "{"), HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST");
    }

    @Test
    void returnsNotFoundForUnknownPatient() {
        DocumentContext body = assertProblem(
                api.get("/api/patients/" + UUID.randomUUID()), HttpStatus.NOT_FOUND, "PATIENT_NOT_FOUND");

        assertThat(body.read("$.instance", String.class)).startsWith("/api/patients/");
    }

    @Test
    void rejectsMalformedIdentifier() {
        assertProblem(api.get("/api/patients/pas-un-uuid"), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");
    }

    @Test
    void searchesPatientsByCodePrefix() {
        String id = api.createPatientAged(40);
        String code = json(api.get("/api/patients/" + id)).read("$.code");

        MvcTestResult result = api.get("/api/patients?code=" + code.toLowerCase());

        assertThat(result).hasStatusOk();
        DocumentContext body = json(result);
        assertThat(body.read("$.totalElements", Integer.class)).isEqualTo(1);
        assertThat(body.read("$.content[0].id", String.class)).isEqualTo(id);
    }

    @Test
    void listsMostRecentPatientsFirstWithBoundedPageSize() {
        api.createPatientAged(50);
        String latest = api.createPatientAged(51);

        MvcTestResult result = api.get("/api/patients?page=-4&size=5000");

        assertThat(result).hasStatusOk();
        DocumentContext body = json(result);
        assertThat(body.read("$.page", Integer.class)).isZero();
        assertThat(body.read("$.size", Integer.class)).isEqualTo(100);
        assertThat(body.read("$.content[0].id", String.class)).isEqualTo(latest);
    }
}
