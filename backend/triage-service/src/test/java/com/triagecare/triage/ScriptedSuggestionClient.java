package com.triagecare.triage;

import com.triagecare.triage.suggestion.AiServiceUnavailableException;
import com.triagecare.triage.suggestion.AiSuggestionStatus;
import com.triagecare.triage.suggestion.ClinicalSummary;
import com.triagecare.triage.suggestion.Hypothesis;
import com.triagecare.triage.suggestion.Orientation;
import com.triagecare.triage.suggestion.PassageReference;
import com.triagecare.triage.suggestion.SourceReference;
import com.triagecare.triage.suggestion.SuggestionClient;
import com.triagecare.triage.suggestion.SuggestionResult;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * ai-service simulé : renvoie la réponse préparée par le test et conserve chaque résumé reçu, pour
 * vérifier ce qui aurait été transmis. Par défaut, il répond « information insuffisante ».
 */
public class ScriptedSuggestionClient implements SuggestionClient {

    public static final String MODEL = "llm-simule";
    public static final String PROMPT_VERSION = "suggestion-v1";
    public static final SourceReference SOURCE =
            new SourceReference("Fièvre chez l'enfant", "3. Paludisme", "2026.12-demo");

    private final List<ClinicalSummary> requests = new CopyOnWriteArrayList<>();
    private volatile Function<ClinicalSummary, SuggestionResult> next = summary -> insufficient();

    @Override
    public SuggestionResult suggest(ClinicalSummary summary) {
        requests.add(summary);
        return next.apply(summary);
    }

    /** Prochaines réponses ; efface l'historique des résumés reçus. */
    public void answer(SuggestionResult result) {
        requests.clear();
        next = summary -> result;
    }

    /** Les prochains appels échouent, comme un ai-service injoignable. */
    public void fail() {
        requests.clear();
        next = summary -> {
            throw new AiServiceUnavailableException("ai-service injoignable (simulé)", null);
        };
    }

    public void reset() {
        answer(insufficient());
    }

    public List<ClinicalSummary> requests() {
        return List.copyOf(requests);
    }

    /** Suggestion sourcée, telle que la renverrait l'ai-service. */
    public static SuggestionResult sourced(Orientation orientation) {
        return sourced(orientation, List.of(SOURCE));
    }

    public static SuggestionResult sourced(Orientation orientation, List<SourceReference> sources) {
        return new SuggestionResult(
                AiSuggestionStatus.SUGGESTED,
                null,
                new SuggestionResult.Content(
                        List.of(new Hypothesis("Paludisme simple", List.of("Fièvre depuis 2 jours"),
                                List.of("Résultat du TDR"))),
                        List.of("Réaliser un TDR", "Réévaluer dans 48 heures"),
                        orientation,
                        sources),
                MODEL,
                PROMPT_VERSION,
                List.of(new PassageReference(SOURCE.document(), SOURCE.version(), SOURCE.section(), 0.81)),
                Instant.parse("2026-12-05T10:00:00Z"));
    }

    public static SuggestionResult insufficient() {
        return new SuggestionResult(AiSuggestionStatus.INSUFFICIENT_INFORMATION,
                "Information insuffisante : les protocoles consultés ne permettent pas de proposer une conduite "
                        + "à tenir pour cette consultation.",
                null, null, PROMPT_VERSION, List.of(), Instant.parse("2026-12-05T10:00:00Z"));
    }
}
