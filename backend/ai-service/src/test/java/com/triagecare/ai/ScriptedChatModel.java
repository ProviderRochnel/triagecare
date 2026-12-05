package com.triagecare.ai;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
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

    private static final Pattern FIRST_PASSAGE =
            Pattern.compile("\\[P1] Document : « (.+?) » — Section : « (.+?) »");

    private final List<Prompt> prompts = new CopyOnWriteArrayList<>();
    private volatile Function<Prompt, String> nextAnswer = prompt -> "{}";
    private volatile RuntimeException nextFailure;

    @Override
    public ChatResponse call(Prompt prompt) {
        prompts.add(prompt);
        if (nextFailure != null) {
            throw nextFailure;
        }
        return new ChatResponse(List.of(new Generation(new AssistantMessage(nextAnswer.apply(prompt)))),
                ChatResponseMetadata.builder().model(MODEL_NAME).build());
    }

    /** Prochaine réponse du modèle ; efface l'historique des prompts. */
    public void answer(String json) {
        answerWith(prompt -> json);
    }

    /**
     * Prochaine réponse construite à partir du prompt reçu. Dans le modèle, {@code %document%} et
     * {@code %section%} sont remplacés par ceux du premier passage fourni, comme le citerait le vrai LLM.
     */
    public void answerCitingFirstPassage(String jsonTemplate) {
        answerWith(prompt -> {
            Matcher passage = FIRST_PASSAGE.matcher(text(prompt));
            if (!passage.find()) {
                throw new IllegalStateException("Aucun passage dans le prompt");
            }
            return jsonTemplate.replace("%document%", passage.group(1)).replace("%section%", passage.group(2));
        });
    }

    public void answerWith(Function<Prompt, String> answer) {
        prompts.clear();
        nextFailure = null;
        nextAnswer = answer;
    }

    /** Le prochain appel échoue, comme un modèle injoignable. */
    public void failWith(RuntimeException failure) {
        prompts.clear();
        nextFailure = failure;
    }

    public List<Prompt> prompts() {
        return List.copyOf(prompts);
    }

    /** Texte complet d'un prompt (message système et message utilisateur). */
    public static String text(Prompt prompt) {
        return String.join("\n", prompt.getInstructions().stream().map(Message::getText).toList());
    }
}
