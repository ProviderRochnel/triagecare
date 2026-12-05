package com.triagecare.ai;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/**
 * LLM simulé pour les tests (CLAUDE.md, règle 6) : renvoie la réponse préparée par le test et
 * conserve chaque prompt reçu, pour vérifier ce qui aurait été transmis au vrai modèle.
 */
public class ScriptedChatModel implements ChatModel {

    public static final String MODEL_NAME = "llm-simule";

    private final List<Prompt> prompts = new CopyOnWriteArrayList<>();
    private volatile String nextAnswer = "{}";
    private volatile RuntimeException nextFailure;

    @Override
    public ChatResponse call(Prompt prompt) {
        prompts.add(prompt);
        if (nextFailure != null) {
            throw nextFailure;
        }
        return new ChatResponse(List.of(new Generation(new AssistantMessage(nextAnswer))),
                ChatResponseMetadata.builder().model(MODEL_NAME).build());
    }

    /** Prochaine réponse du modèle ; efface l'historique des prompts. */
    public void answer(String json) {
        prompts.clear();
        nextFailure = null;
        nextAnswer = json;
    }

    /** Le prochain appel échoue, comme un modèle injoignable. */
    public void failWith(RuntimeException failure) {
        prompts.clear();
        nextFailure = failure;
    }

    public List<Prompt> prompts() {
        return List.copyOf(prompts);
    }
}
