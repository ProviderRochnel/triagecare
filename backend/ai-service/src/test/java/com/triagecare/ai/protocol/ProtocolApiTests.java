package com.triagecare.ai.protocol;

import static com.triagecare.ai.TestApi.assertProblem;
import static com.triagecare.ai.TestApi.json;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.DocumentContext;
import com.triagecare.ai.AiIntegrationTest;
import com.triagecare.ai.TestApi;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@AiIntegrationTest
class ProtocolApiTests {

    private static final String FEVER = "Fièvre chez l'enfant de 2 mois à 5 ans";
    private static final String COUGH = "Toux ou difficultés respiratoires chez l'enfant de 2 mois à 5 ans";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private ProtocolService protocols;

    private TestApi api;

    @BeforeEach
    void setUp() {
        api = new TestApi(mvc);
    }

    @Test
    void demonstrationProtocolsAreIndexedAtStartup() {
        MvcTestResult result = api.get("/api/protocols");

        assertThat(result).hasStatusOk();
        List<Map<String, Object>> seeded = json(result).read(
                "$[?(@.version == '2026.12-demo.2')]");
        assertThat(seeded).extracting(protocol -> protocol.get("title")).contains(FEVER, COUGH);
        assertThat(seeded).allSatisfy(protocol -> {
            assertThat(protocol.get("active")).isEqualTo(true);
            assertThat((Integer) protocol.get("chunkCount")).isGreaterThanOrEqualTo(7);
            assertThat(protocol.get("embeddingModel")).isEqualTo("gemini-embedding-001");
        });
    }

    @Test
    void importsAProtocolAndMakesItSearchable() {
        String title = "Protocole de test " + UUID.randomUUID();

        MvcTestResult result = api.post("/api/protocols", """
                {"title": "%s", "version": "1", "source": "Test",
                 "content": "# Titre\\n## Pied diabétique\\nInspecter quotidiennement le pied diabétique ulcéré.\\n## Autre\\nTexte sans rapport."}
                """.formatted(title));

        assertThat(result).hasStatus(HttpStatus.CREATED);
        DocumentContext body = json(result);
        assertThat(body.read("$.title", String.class)).isEqualTo(title);
        assertThat(body.read("$.chunkCount", Integer.class)).isEqualTo(2);
        assertThat(body.read("$.active", Boolean.class)).isTrue();
        assertThat(result.getResponse().getHeader("Location"))
                .isEqualTo("/api/protocols/" + body.read("$.id", String.class));

        List<RetrievedPassage> passages = protocols.search("pied diabétique ulcéré");
        assertThat(passages).first().satisfies(passage -> {
            assertThat(passage.document()).isEqualTo(title);
            assertThat(passage.section()).isEqualTo("Pied diabétique");
            assertThat(passage.version()).isEqualTo("1");
            assertThat(passage.similarity()).isBetween(0.2, 1.0);
        });
    }

    @Test
    void searchFindsTheRelevantSectionOfTheDemonstrationProtocols() {
        List<RetrievedPassage> passages = protocols.search("raideur de la nuque fontanelle bombée méningite");

        assertThat(passages).first().satisfies(passage -> {
            assertThat(passage.document()).isEqualTo(FEVER);
            assertThat(passage.section()).isEqualTo("2. Évaluer la fièvre");
        });
    }

    @Test
    void searchIgnoresPassagesBelowTheSimilarityThreshold() {
        assertThat(protocols.search("xylophone zeppelin quasar")).isEmpty();
    }

    @Test
    void aNewVersionReplacesThePreviousOne() {
        String title = "Protocole versionné " + UUID.randomUUID();
        api.post("/api/protocols", """
                {"title": "%s", "version": "v1", "source": "Test", "content": "## Ancienne\\nAncienne consigne obsolète périmée."}
                """.formatted(title));

        MvcTestResult result = api.post("/api/protocols", """
                {"title": "%s", "version": "v2", "source": "Test", "content": "## Nouvelle\\nNouvelle consigne actualisée récente."}
                """.formatted(title));

        assertThat(result).hasStatus(HttpStatus.CREATED);
        List<Map<String, Object>> versions = json(api.get("/api/protocols")).read(
                "$[?(@.title == '" + title + "')]");
        assertThat(versions).extracting(v -> v.get("version") + ":" + v.get("active"))
                .containsExactlyInAnyOrder("v1:false", "v2:true");
        assertThat(protocols.search("consigne obsolète périmée actualisée récente"))
                .filteredOn(passage -> passage.document().equals(title))
                .extracting(RetrievedPassage::version)
                .containsOnly("v2");
    }

    @Test
    void rejectsAVersionThatIsAlreadyImported() {
        String body = """
                {"title": "%s", "version": "1", "source": "Test", "content": "## Section\\nTexte."}
                """.formatted("Doublon " + UUID.randomUUID());
        api.post("/api/protocols", body);

        assertProblem(api.post("/api/protocols", body), HttpStatus.CONFLICT, "PROTOCOL_VERSION_EXISTS");
    }

    @Test
    void rejectsAProtocolWithoutText() {
        assertProblem(api.post("/api/protocols", """
                {"title": "Vide", "version": "1", "source": "Test", "content": "# Seulement un titre"}
                """), HttpStatus.BAD_REQUEST, "PROTOCOL_EMPTY");
    }

    @Test
    void reportsMissingFields() {
        DocumentContext body = assertProblem(api.post("/api/protocols", """
                {"title": " ", "content": "Texte"}
                """), HttpStatus.BAD_REQUEST, "VALIDATION_ERROR");

        List<String> fields = body.read("$.errors[*].field");
        assertThat(fields).contains("title", "version", "source");
    }
}
