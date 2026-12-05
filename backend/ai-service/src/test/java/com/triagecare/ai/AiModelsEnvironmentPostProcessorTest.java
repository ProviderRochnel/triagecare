package com.triagecare.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.logging.DeferredLogFactory;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.util.StringUtils;

class AiModelsEnvironmentPostProcessorTest {

    private final AiModelsEnvironmentPostProcessor processor =
            new AiModelsEnvironmentPostProcessor((DeferredLogFactory) Supplier::get);

    @Test
    void withoutKeyTheGoogleAutoConfigurationsAreExcluded() {
        MockEnvironment environment = new MockEnvironment().withProperty(AiModelsEnvironmentPostProcessor.API_KEY, " ");

        processor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(excluded(environment))
                .containsExactlyElementsOf(AiModelsEnvironmentPostProcessor.GOOGLE_GENAI_AUTO_CONFIGURATIONS);
    }

    @Test
    void existingExclusionsAreKept() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty(AiModelsEnvironmentPostProcessor.EXCLUDE, "com.exemple.UneConfiguration");

        processor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(excluded(environment)).startsWith("com.exemple.UneConfiguration")
                .containsAll(AiModelsEnvironmentPostProcessor.GOOGLE_GENAI_AUTO_CONFIGURATIONS);
    }

    @Test
    void withAKeyNothingChanges() {
        MockEnvironment environment = new MockEnvironment().withProperty(AiModelsEnvironmentPostProcessor.API_KEY, "cle");

        processor.postProcessEnvironment(environment, new SpringApplication());

        assertThat(environment.getPropertySources().contains(AiModelsEnvironmentPostProcessor.PROPERTY_SOURCE)).isFalse();
        assertThat(environment.getProperty(AiModelsEnvironmentPostProcessor.EXCLUDE)).isNull();
    }

    private static List<String> excluded(MockEnvironment environment) {
        return List.copyOf(StringUtils.commaDelimitedListToSet(
                environment.getProperty(AiModelsEnvironmentPostProcessor.EXCLUDE)));
    }
}
