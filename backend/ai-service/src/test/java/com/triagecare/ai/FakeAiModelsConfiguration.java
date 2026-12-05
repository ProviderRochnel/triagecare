package com.triagecare.ai;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/** Remplace Gemini par des modèles simulés : aucun test n'appelle d'API externe. */
@TestConfiguration(proxyBeanMethods = false)
class FakeAiModelsConfiguration {

    @Bean
    HashingEmbeddingModel embeddingModel() {
        return new HashingEmbeddingModel();
    }

    @Bean
    ScriptedChatModel chatModel() {
        return new ScriptedChatModel();
    }
}
