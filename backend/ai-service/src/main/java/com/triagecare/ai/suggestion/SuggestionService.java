package com.triagecare.ai.suggestion;

import com.triagecare.ai.common.DomainException;
import com.triagecare.ai.common.ErrorCode;
import com.triagecare.ai.protocol.ProtocolService;
import com.triagecare.ai.protocol.RetrievedPassage;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Suggestions sourcées (F-06) : recherche des passages pertinents, génération par le LLM, puis
 * contrôle de la réponse. Sans passage pertinent, le LLM n'est pas appelé (RG-04).
 */
@Service
public class SuggestionService {

    private static final Logger LOG = LoggerFactory.getLogger(SuggestionService.class);

    private final ProtocolService protocols;
    /** {@code null} quand aucune clé Gemini n'est configurée. */
    private final ChatModel chatModel;
    private final SuggestionPrompts prompts;
    private final SuggestionValidator validator = new SuggestionValidator();
    private final Clock clock;
    private final String configuredModel;

    SuggestionService(ProtocolService protocols, Optional<ChatModel> chatModel, SuggestionPrompts prompts,
            Clock clock,
            @Value("${spring.ai.google.genai.chat.model:inconnu}") String configuredModel) {
        this.protocols = protocols;
        this.chatModel = chatModel.orElse(null);
        this.prompts = prompts;
        this.clock = clock;
        this.configuredModel = configuredModel;
    }

    public SuggestionResponse suggest(SuggestionRequest request) {
        List<RetrievedPassage> passages = retrievePassages(request);
        if (passages.isEmpty()) {
            return response(SuggestionStatus.INSUFFICIENT_INFORMATION, SuggestionValidator.INSUFFICIENT_INFORMATION,
                    null, null, passages);
        }
        ChatResponse answer = generate(request, passages);
        String model = answer.getMetadata() != null && answer.getMetadata().getModel() != null
                && !answer.getMetadata().getModel().isBlank() ? answer.getMetadata().getModel() : configuredModel;
        String text = answer.getResult() == null ? null : answer.getResult().getOutput().getText();
        SuggestionValidator.Outcome outcome =
                validator.validate(text, passages, !request.dangerAlerts().isEmpty());
        LOG.info("Suggestion {} ({} passages, modèle {}, prompt {})", outcome.status(), passages.size(), model,
                SuggestionPrompts.VERSION);
        return response(outcome.status(), outcome.message(), outcome.suggestion(), model, passages);
    }

    private List<RetrievedPassage> retrievePassages(SuggestionRequest request) {
        try {
            return protocols.search(prompts.retrievalQueries(request));
        } catch (RuntimeException e) {
            throw unavailable("recherche des passages", e);
        }
    }

    private ChatResponse generate(SuggestionRequest request, List<RetrievedPassage> passages) {
        if (chatModel == null) {
            throw unavailable("génération", new IllegalStateException("aucun modèle de chat configuré"));
        }
        Prompt prompt = new Prompt(List.of(
                new SystemMessage(prompts.system()),
                new UserMessage(prompts.user(request, passages))));
        try {
            ChatResponse response = chatModel.call(prompt);
            if (response == null) {
                throw new IllegalStateException("réponse vide");
            }
            return response;
        } catch (RuntimeException e) {
            throw unavailable("génération", e);
        }
    }

    private static DomainException unavailable(String step, RuntimeException cause) {
        LOG.warn("Service d'IA indisponible ({}) : {}", step, cause.toString());
        return new DomainException(ErrorCode.AI_UNAVAILABLE,
                "Le service d'IA ne répond pas pour le moment. Les alertes de danger restent valables ; "
                        + "réessayez plus tard.");
    }

    private SuggestionResponse response(SuggestionStatus status, String message, Suggestion suggestion, String model,
            List<RetrievedPassage> passages) {
        return new SuggestionResponse(status, message, suggestion, model, SuggestionPrompts.VERSION,
                passages.stream()
                        .map(passage -> new SuggestionResponse.PassageReference(passage.document(), passage.version(),
                                passage.section(), Math.round(passage.similarity() * 1000) / 1000.0))
                        .toList(),
                clock.instant());
    }
}
