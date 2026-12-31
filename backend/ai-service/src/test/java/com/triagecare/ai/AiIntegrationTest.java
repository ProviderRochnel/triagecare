package com.triagecare.ai;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

/**
 * Test d'intégration de l'ai-service : vrai PostgreSQL + pgvector (Testcontainers), Gemini désactivé
 * et remplacé par des modèles simulés. Contexte partagé entre toutes les classes annotées.
 * Le seuil de similarité est abaissé : la vectorisation simulée produit des scores plus faibles.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "spring.ai.model.chat=none",
            "spring.ai.model.embedding.text=none",
            "triagecare.rag.min-similarity=0.2"
        })
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, FakeAiModelsConfiguration.class})
public @interface AiIntegrationTest {}
