package com.triagecare.ai;

import static com.triagecare.ai.TestApi.assertProblem;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * Sans clé Gemini (dépôt cloné sans {@code .env}, CI), le service démarre quand même, sans modèle
 * d'IA, et répond « IA indisponible » : la stack reste utilisable, alertes de danger comprises.
 */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.ai.google.genai.api-key=", "spring.ai.google.genai.embedding.api-key="})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class KeylessStartupTests {

    @Autowired
    private ApplicationContext context;

    @Autowired
    private MockMvcTester mvc;

    @Test
    void startsWithoutAiModelsAndAnswersUnavailable() {
        TestApi api = new TestApi(mvc);

        assertThat(context.getBeanNamesForType(ChatModel.class)).isEmpty();
        assertThat(context.getBeanNamesForType(EmbeddingModel.class)).isEmpty();
        assertThat(api.get("/actuator/health")).hasStatusOk();
        assertProblem(api.post("/internal/suggestions", """
                {"ageInMonths": 24, "sex": "MALE", "symptoms": [{"code": "FEVER", "label": "Fièvre"}],
                 "dangerAlerts": []}
                """), HttpStatus.SERVICE_UNAVAILABLE, "AI_UNAVAILABLE");
        assertProblem(api.post("/api/protocols", """
                {"title": "Protocole test", "version": "1", "source": "Test", "content": "Texte du protocole de test."}
                """), HttpStatus.SERVICE_UNAVAILABLE, "AI_UNAVAILABLE");
    }
}
