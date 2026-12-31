package com.triagecare.ai.suggestion;

import com.triagecare.ai.common.MedicalDisclaimer;
import com.triagecare.ai.protocol.RetrievedPassage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Contrôle de la réponse du LLM avant qu'elle n'atteigne le soignant (cahier des charges, § 10) :
 * format JSON attendu, au moins une source, chaque source parmi les passages réellement fournis
 * (RG-04), aucune posologie (RG-05). L'orientation ne peut pas être inférieure à URGENCE quand
 * une règle a levé une alerte de danger (RG-02). L'avertissement est toujours celui de l'application.
 */
public final class SuggestionValidator {

    private static final Logger LOG = LoggerFactory.getLogger(SuggestionValidator.class);

    static final String INSUFFICIENT_INFORMATION = "Information insuffisante : les protocoles consultés ne permettent "
            + "pas de proposer une conduite à tenir pour cette consultation.";
    static final String INVALID_FORMAT =
            "Suggestion écartée : la réponse de l'IA ne respecte pas le format attendu.";
    static final String UNKNOWN_SOURCE =
            "Suggestion écartée : la réponse de l'IA cite une source absente des protocoles consultés.";
    static final String DOSAGE = "Suggestion écartée : la réponse de l'IA contenait une posologie, ce qui est interdit.";
    static final String ORIENTATION_RAISED =
            "Orientation relevée à URGENCE : une alerte de danger a été levée par les règles.";

    private static final int MAX_HYPOTHESES = 5;
    private static final int MAX_ITEMS = 10;

    /** Résultat du contrôle : la suggestion n'est présente que si le statut est {@code SUGGESTED}. */
    public record Outcome(SuggestionStatus status, Suggestion suggestion, String message) {

        static Outcome rejected(String message) {
            return new Outcome(SuggestionStatus.REJECTED, null, message);
        }
    }

    private final JsonMapper json = JsonMapper.builder()
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    public Outcome validate(String answer, List<RetrievedPassage> passages, boolean dangerAlertRaised) {
        Suggestion raw = parse(answer);
        if (raw == null) {
            return Outcome.rejected(INVALID_FORMAT);
        }
        List<Suggestion.Hypothesis> hypotheses = new ArrayList<>();
        for (Suggestion.Hypothesis hypothesis : limit(raw.hypotheses(), MAX_HYPOTHESES)) {
            if (hypothesis == null || isBlank(hypothesis.pathologie())) {
                return Outcome.rejected(INVALID_FORMAT);
            }
            hypotheses.add(new Suggestion.Hypothesis(hypothesis.pathologie().strip(),
                    clean(hypothesis.arguments()), clean(hypothesis.elementsARechercher())));
        }
        List<Suggestion.Source> cited = limit(raw.sources(), MAX_ITEMS);
        if (hypotheses.isEmpty() || cited.isEmpty()) {
            return new Outcome(SuggestionStatus.INSUFFICIENT_INFORMATION, null, INSUFFICIENT_INFORMATION);
        }
        if (raw.orientation() == null) {
            return Outcome.rejected(INVALID_FORMAT);
        }
        List<Suggestion.Source> sources = new ArrayList<>();
        for (Suggestion.Source source : cited) {
            Optional<RetrievedPassage> passage = matchingPassage(source, passages);
            if (passage.isEmpty()) {
                LOG.warn("Source inventée par l'IA : « {} » / « {} »",
                        source == null ? null : source.document(), source == null ? null : source.section());
                return Outcome.rejected(UNKNOWN_SOURCE);
            }
            Suggestion.Source canonical = new Suggestion.Source(
                    passage.get().document(), passage.get().section(), passage.get().version());
            if (!sources.contains(canonical)) {
                sources.add(canonical);
            }
        }
        List<String> conduct = clean(raw.conduiteATenir());
        Optional<String> dosage = texts(hypotheses, conduct).map(DosageDetector::find)
                .flatMap(Optional::stream)
                .findFirst();
        if (dosage.isPresent()) {
            LOG.warn("Posologie détectée dans la réponse de l'IA : « {} »", dosage.get());
            return Outcome.rejected(DOSAGE);
        }
        Orientation orientation = raw.orientation();
        String message = null;
        if (dangerAlertRaised && orientation != Orientation.URGENCE) {
            orientation = Orientation.URGENCE;
            message = ORIENTATION_RAISED;
        }
        return new Outcome(SuggestionStatus.SUGGESTED,
                new Suggestion(hypotheses, conduct, orientation, sources, MedicalDisclaimer.TEXT), message);
    }

    private Suggestion parse(String answer) {
        if (isBlank(answer)) {
            return null;
        }
        try {
            return json.readValue(stripCodeFence(answer), Suggestion.class);
        } catch (JacksonException e) {
            LOG.warn("Réponse de l'IA illisible : {}", e.getOriginalMessage());
            return null;
        }
    }

    /** Certains modèles entourent le JSON d'un bloc de code Markdown malgré la consigne. */
    private static String stripCodeFence(String answer) {
        String text = answer.strip();
        if (text.startsWith("```")) {
            int firstLineEnd = text.indexOf('\n');
            int closing = text.lastIndexOf("```");
            if (firstLineEnd > 0 && closing > firstLineEnd) {
                return text.substring(firstLineEnd + 1, closing).strip();
            }
        }
        return text;
    }

    private static Optional<RetrievedPassage> matchingPassage(Suggestion.Source source, List<RetrievedPassage> passages) {
        if (source == null || isBlank(source.document()) || isBlank(source.section())) {
            return Optional.empty();
        }
        String document = normalize(source.document());
        String section = normalize(source.section());
        return passages.stream()
                .filter(passage -> normalize(passage.document()).equals(document)
                        && normalize(passage.section()).equals(section))
                .findFirst();
    }

    private static String normalize(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replace('’', '\'')
                .replaceAll("[«»\"]", "")
                .replaceAll("\\s+", " ")
                .strip();
    }

    private static Stream<String> texts(List<Suggestion.Hypothesis> hypotheses, List<String> conduct) {
        return Stream.concat(
                hypotheses.stream().flatMap(hypothesis -> Stream.concat(
                        Stream.of(hypothesis.pathologie()),
                        Stream.concat(hypothesis.arguments().stream(), hypothesis.elementsARechercher().stream()))),
                conduct.stream());
    }

    private static List<String> clean(List<String> items) {
        return limit(items, MAX_ITEMS).stream()
                .filter(item -> !isBlank(item))
                .map(String::strip)
                .toList();
    }

    private static <T> List<T> limit(List<T> items, int max) {
        return items == null ? List.of() : items.subList(0, Math.min(items.size(), max));
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
