package com.triagecare.triage;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

/**
 * Test d'intégration complet contre un vrai PostgreSQL (Testcontainers). Toutes les classes
 * annotées partagent le même contexte Spring, donc le même conteneur : les données s'y cumulent,
 * chaque test crée ses propres patients et ne suppose jamais une base vide. L'ai-service est
 * remplacé par {@link ScriptedSuggestionClient}.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Import({TestcontainersConfiguration.class, FakeAiServiceConfiguration.class})
public @interface IntegrationTest {}
