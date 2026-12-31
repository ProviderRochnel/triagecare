package com.triagecare.triage.suggestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class RestSuggestionClientTest {

    private static final String URL = "http://ai-service:8082/internal/suggestions";

    private static final ClinicalSummary SUMMARY = new ClinicalSummary(24, "MALE", null, 2,
            new ClinicalSummary.Vitals(new BigDecimal("38.6"), null, 32, 97, null, null, null),
            List.of(new ClinicalSummary.Symptom("FEVER", "Fièvre", "MODERATE")),
            List.of(new ClinicalSummary.Alert("PCIME-SG-03", "Convulsions")));

    private final RestClient.Builder builder = RestClient.builder().baseUrl("http://ai-service:8082");
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final RestSuggestionClient client = new RestSuggestionClient(builder.build());

    @Test
    void postsTheSummaryAndReadsTheSuggestion() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.ageInMonths").value(24))
                .andExpect(jsonPath("$.symptoms[0].code").value("FEVER"))
                .andExpect(jsonPath("$.dangerAlerts[0].ruleId").value("PCIME-SG-03"))
                .andRespond(withSuccess("""
                        {"status": "SUGGESTED", "message": null,
                         "suggestion": {"hypotheses": [{"pathologie": "Paludisme simple", "arguments": ["Fièvre"],
                                                        "elements_a_rechercher": ["TDR"]}],
                                        "conduite_a_tenir": ["Réaliser un TDR"], "orientation": "URGENCE",
                                        "sources": [{"document": "Fièvre chez l'enfant", "section": "3. Paludisme",
                                                     "version": "2026.12-demo"}],
                                        "avertissement": "Aide à la décision"},
                         "model": "gemini-3.5-flash", "promptVersion": "suggestion-v1",
                         "passages": [{"document": "Fièvre chez l'enfant", "version": "2026.12-demo",
                                       "section": "3. Paludisme", "similarity": 0.812}],
                         "generatedAt": "2026-12-05T10:00:00Z", "nouveauChamp": true}
                        """, MediaType.APPLICATION_JSON));

        SuggestionResult result = client.suggest(SUMMARY);

        server.verify();
        assertThat(result.status()).isEqualTo(AiSuggestionStatus.SUGGESTED);
        assertThat(result.suggestion().orientation()).isEqualTo(Orientation.URGENCE);
        assertThat(result.suggestion().conduct()).containsExactly("Réaliser un TDR");
        assertThat(result.suggestion().hypotheses().getFirst().elementsARechercher()).containsExactly("TDR");
        assertThat(result.suggestion().sources()).containsExactly(
                new SourceReference("Fièvre chez l'enfant", "3. Paludisme", "2026.12-demo"));
        assertThat(result.passages()).singleElement().extracting(PassageReference::similarity).isEqualTo(0.812);
        assertThat(result.model()).isEqualTo("gemini-3.5-flash");
    }

    @Test
    void anHttpErrorMeansTheAiIsUnavailable() {
        server.expect(requestTo(URL)).andRespond(withServiceUnavailable());

        assertThatThrownBy(() -> client.suggest(SUMMARY)).isInstanceOf(AiServiceUnavailableException.class);
    }

    @Test
    void aNetworkFailureMeansTheAiIsUnavailable() {
        server.expect(requestTo(URL)).andRespond(withException(new IOException("Connection refused")));

        assertThatThrownBy(() -> client.suggest(SUMMARY)).isInstanceOf(AiServiceUnavailableException.class);
    }

    @Test
    void anUnreadableAnswerMeansTheAiIsUnavailable() {
        server.expect(requestTo(URL)).andRespond(withSuccess("{\"status\": \"INCONNU\"}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.suggest(SUMMARY)).isInstanceOf(AiServiceUnavailableException.class);
    }

    @Test
    void anAnswerWithoutStatusMeansTheAiIsUnavailable() {
        server.expect(requestTo(URL)).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.suggest(SUMMARY)).isInstanceOf(AiServiceUnavailableException.class);
    }
}
