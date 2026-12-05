package com.triagecare.ai;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.logging.Log;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.logging.DeferredLogFactory;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.StringUtils;

/**
 * Sans clé Gemini, écarte les configurations automatiques Google GenAI : sans clé, le client Google
 * exige un projet Vertex AI et le service refuserait de démarrer (donc toute la stack, la gateway
 * attendant l'ai-service). Le service démarre alors sans modèle d'IA : recherche, import de protocole
 * et suggestions répondent « IA indisponible » (503), et les alertes de danger du triage-service
 * restent pleinement fonctionnelles.
 *
 * <p>Les exclusions déjà déclarées dans {@code spring.autoconfigure.exclude} sont conservées.
 */
public class AiModelsEnvironmentPostProcessor implements EnvironmentPostProcessor {

    static final String API_KEY = "spring.ai.google.genai.api-key";
    static final String EXCLUDE = "spring.autoconfigure.exclude";
    static final String PROPERTY_SOURCE = "triagecare-ai-sans-cle";

    private static final String PACKAGE = "org.springframework.ai.model.google.genai.autoconfigure.";

    /** Configurations automatiques du module Spring AI Google GenAI (fichier AutoConfiguration.imports). */
    static final List<String> GOOGLE_GENAI_AUTO_CONFIGURATIONS = List.of(
            PACKAGE + "chat.GoogleGenAiChatAutoConfiguration",
            PACKAGE + "embedding.GoogleGenAiEmbeddingConnectionAutoConfiguration",
            PACKAGE + "embedding.GoogleGenAiTextEmbeddingAutoConfiguration",
            PACKAGE + "image.GoogleGenAiImageConnectionAutoConfiguration",
            PACKAGE + "image.GoogleGenAiImageAutoConfiguration",
            PACKAGE + "tts.GoogleGenAiTextToSpeechConnectionAutoConfiguration",
            PACKAGE + "tts.GoogleGenAiTextToSpeechAutoConfiguration",
            PACKAGE + "transcription.GoogleGenAiTranscriptionConnectionAutoConfiguration",
            PACKAGE + "transcription.GoogleGenAiTranscriptionAutoConfiguration");

    private final Log log;

    public AiModelsEnvironmentPostProcessor(DeferredLogFactory logFactory) {
        this.log = logFactory.getLog(AiModelsEnvironmentPostProcessor.class);
    }

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (StringUtils.hasText(environment.getProperty(API_KEY))) {
            return;
        }
        Set<String> excluded = new LinkedHashSet<>(
                StringUtils.commaDelimitedListToSet(environment.getProperty(EXCLUDE, "")));
        excluded.remove("");
        excluded.addAll(GOOGLE_GENAI_AUTO_CONFIGURATIONS);
        environment.getPropertySources().addFirst(new MapPropertySource(PROPERTY_SOURCE,
                Map.of(EXCLUDE, String.join(",", excluded))));
        log.warn("Aucune clé Gemini (GEMINI_API_KEY) : l'ai-service démarre sans modèle d'IA, "
                + "les suggestions répondront « IA indisponible ».");
    }
}
