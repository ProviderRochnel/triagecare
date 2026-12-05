package com.triagecare.triage.symptom;

import static com.triagecare.triage.TestApi.json;
import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.DocumentContext;
import com.triagecare.triage.IntegrationTest;
import com.triagecare.triage.TestApi;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@IntegrationTest
class SymptomCatalogApiTests {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void listsDangerSignsFirstThenEveryOtherSymptomByCategory() {
        MvcTestResult result = new TestApi(mvc).get("/api/symptoms");

        assertThat(result).hasStatusOk();
        DocumentContext body = json(result);
        assertThat(body.read("$[0].category", String.class)).isEqualTo("DANGER_SIGN");
        assertThat(body.read("$[0].label", String.class)).isEqualTo("Signes généraux de danger");
        assertThat(body.read("$[0].symptoms[*].code", List.class)).containsExactly(
                "UNABLE_TO_DRINK_OR_BREASTFEED", "VOMITS_EVERYTHING", "CONVULSIONS", "LETHARGIC_OR_UNCONSCIOUS");
        assertThat(body.read("$[0].symptoms[2].label", String.class)).isEqualTo("Convulsions");

        List<String> allCodes = body.read("$[*].symptoms[*].code");
        assertThat(allCodes).hasSize(SymptomCode.values().length).doesNotHaveDuplicates();
    }
}
