package com.triagecare.triage;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Raccourcis pour appeler l'API dans les tests d'intégration et lire les réponses JSON en UTF-8. */
public final class TestApi {

    private final MockMvcTester mvc;

    public TestApi(MockMvcTester mvc) {
        this.mvc = mvc;
    }

    public MvcTestResult get(String uri) {
        return mvc.get().uri(uri).accept(MediaType.APPLICATION_JSON).exchange();
    }

    public MvcTestResult post(String uri, String jsonBody) {
        return mvc.post().uri(uri)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .content(jsonBody)
                .exchange();
    }

    public MvcTestResult post(String uri) {
        return mvc.post().uri(uri).accept(MediaType.APPLICATION_JSON).exchange();
    }

    /** Crée un patient et renvoie son identifiant. */
    public String createPatient(String jsonBody) {
        MvcTestResult result = post("/api/patients", jsonBody);
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return json(result).read("$.id");
    }

    /** Crée un patient d'âge déclaré (années révolues) et renvoie son identifiant. */
    public String createPatientAged(int years) {
        return createPatient("""
                {"ageYears": %d, "sex": "FEMALE"}
                """.formatted(years));
    }

    /** Crée une consultation et renvoie son identifiant. */
    public String createConsultation(String jsonBody) {
        MvcTestResult result = post("/api/consultations", jsonBody);
        assertThat(result).hasStatus(HttpStatus.CREATED);
        return json(result).read("$.id");
    }

    public static DocumentContext json(MvcTestResult result) {
        try {
            return JsonPath.parse(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Vérifie une réponse d'erreur ProblemDetail : statut HTTP et code métier. */
    public static DocumentContext assertProblem(MvcTestResult result, HttpStatus status, String code) {
        assertThat(result).hasStatus(status);
        DocumentContext body = json(result);
        assertThat(body.read("$.status", Integer.class)).isEqualTo(status.value());
        assertThat(body.read("$.code", String.class)).isEqualTo(code);
        assertThat(body.read("$.title", String.class)).isNotBlank();
        return body;
    }
}
