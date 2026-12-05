package com.triagecare.triage.suggestion;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Suggestions de l'IA (F-06) vues du triage-service : appel à l'ai-service, garde-fous de dernier
 * niveau et enregistrement de chaque demande (RG-06). Une panne de l'IA est enregistrée comme
 * {@link AiSuggestionStatus#UNAVAILABLE} et n'empêche jamais l'affichage des alertes de danger.
 */
@Service
public class AiSuggestionService {

    static final String UNAVAILABLE_MESSAGE = "Le service d'IA ne répond pas pour le moment. Les alertes de danger "
            + "restent valables ; vous pouvez redemander une suggestion.";
    static final String INCOMPLETE_MESSAGE =
            "Suggestion écartée : la réponse de l'IA n'indique pas d'orientation, d'hypothèse ou de source.";
    static final String ORIENTATION_RAISED_MESSAGE =
            "Orientation relevée à URGENCE : une alerte de danger a été levée par les règles.";

    private static final Logger LOG = LoggerFactory.getLogger(AiSuggestionService.class);
    private static final TypeReference<List<Hypothesis>> HYPOTHESES = new TypeReference<>() {};
    private static final TypeReference<List<String>> STRINGS = new TypeReference<>() {};
    private static final TypeReference<List<SourceReference>> SOURCES = new TypeReference<>() {};

    private final SuggestionClient client;
    private final AiSuggestionRepository repository;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    AiSuggestionService(SuggestionClient client, AiSuggestionRepository repository, JsonMapper jsonMapper,
            Clock clock) {
        this.client = client;
        this.repository = repository;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    /**
     * Demande une suggestion et l'enregistre quel qu'en soit le résultat. À appeler hors transaction :
     * l'appel à l'IA peut durer plusieurs secondes et ne doit pas retenir de connexion à la base.
     */
    public AiSuggestionResponse request(UUID consultationId, ClinicalSummary summary) {
        AiSuggestion suggestion;
        try {
            suggestion = fromResult(consultationId, client.suggest(summary), !summary.dangerAlerts().isEmpty());
        } catch (AiServiceUnavailableException e) {
            LOG.warn("Suggestion indisponible pour la consultation {} : {}", consultationId, e.getMessage());
            suggestion = new AiSuggestion(consultationId, AiSuggestionStatus.UNAVAILABLE, UNAVAILABLE_MESSAGE, null,
                    "[]", "[]", "[]", "[]", null, null, clock.instant());
        }
        repository.save(suggestion);
        LOG.info("Suggestion {} enregistrée pour la consultation {} (modèle {}, prompt {})", suggestion.getStatus(),
                consultationId, suggestion.getModel(), suggestion.getPromptVersion());
        return toResponse(suggestion);
    }

    /** Dernière suggestion enregistrée pour la consultation, ou {@code null} s'il n'y en a pas. */
    @Transactional(readOnly = true)
    public AiSuggestionResponse latestFor(UUID consultationId) {
        return repository.findFirstByConsultationIdOrderByCreatedAtDesc(consultationId)
                .map(this::toResponse)
                .orElse(null);
    }

    private AiSuggestion fromResult(UUID consultationId, SuggestionResult result, boolean dangerAlerts) {
        String passages = write(result.passages());
        SuggestionResult.Content content = result.suggestion();
        if (result.status() != AiSuggestionStatus.SUGGESTED) {
            return withoutContent(consultationId, result.status(), result.message(), passages, result);
        }
        if (content == null || content.orientation() == null || isEmpty(content.hypotheses())
                || isEmpty(content.sources())) {
            LOG.warn("Réponse de l'ai-service incomplète pour la consultation {} : suggestion écartée", consultationId);
            return withoutContent(consultationId, AiSuggestionStatus.REJECTED, INCOMPLETE_MESSAGE, passages, result);
        }
        Orientation orientation = content.orientation();
        String message = result.message();
        if (dangerAlerts && orientation != Orientation.URGENCE) {
            // RG-01 / RG-02 : l'IA ne peut pas minimiser une alerte levée par les règles.
            LOG.warn("Orientation {} proposée malgré une alerte de danger (consultation {}) : relevée à URGENCE",
                    orientation, consultationId);
            orientation = Orientation.URGENCE;
            message = ORIENTATION_RAISED_MESSAGE;
        }
        return new AiSuggestion(consultationId, AiSuggestionStatus.SUGGESTED, message, orientation,
                write(content.hypotheses()), write(content.conduct()), write(content.sources()), passages,
                result.model(), result.promptVersion(), clock.instant());
    }

    private AiSuggestion withoutContent(UUID consultationId, AiSuggestionStatus status, String message,
            String passages, SuggestionResult result) {
        return new AiSuggestion(consultationId, status, message, null, "[]", "[]", "[]", passages, result.model(),
                result.promptVersion(), clock.instant());
    }

    private AiSuggestionResponse toResponse(AiSuggestion suggestion) {
        return new AiSuggestionResponse(
                suggestion.getStatus(),
                suggestion.getMessage(),
                suggestion.getOrientation(),
                jsonMapper.readValue(suggestion.getHypotheses(), HYPOTHESES),
                jsonMapper.readValue(suggestion.getConduct(), STRINGS),
                jsonMapper.readValue(suggestion.getSources(), SOURCES),
                suggestion.getModel(),
                suggestion.getPromptVersion(),
                suggestion.getCreatedAt());
    }

    private String write(List<?> values) {
        return jsonMapper.writeValueAsString(values == null ? List.of() : values);
    }

    private static boolean isEmpty(List<?> values) {
        return values == null || values.isEmpty();
    }
}
