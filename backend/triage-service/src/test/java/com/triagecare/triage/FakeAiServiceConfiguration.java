package com.triagecare.triage;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/** Remplace l'appel HTTP à l'ai-service par un client simulé, partagé par tous les tests d'intégration. */
@TestConfiguration(proxyBeanMethods = false)
public class FakeAiServiceConfiguration {

    @Bean
    @Primary
    ScriptedSuggestionClient scriptedSuggestionClient() {
        return new ScriptedSuggestionClient();
    }
}
