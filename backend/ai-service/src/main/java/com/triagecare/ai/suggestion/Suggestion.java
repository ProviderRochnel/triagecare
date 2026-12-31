package com.triagecare.ai.suggestion;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;

/**
 * Suggestion au format JSON imposé par le cahier des charges (§ 10). Les clés sont en français
 * car elles font partie de ce contrat.
 */
@JsonPropertyOrder({"hypotheses", "conduite_a_tenir", "orientation", "sources", "avertissement"})
public record Suggestion(
        List<Hypothesis> hypotheses,
        @JsonProperty("conduite_a_tenir") List<String> conduiteATenir,
        Orientation orientation,
        List<Source> sources,
        String avertissement) {

    @JsonPropertyOrder({"pathologie", "arguments", "elements_a_rechercher"})
    public record Hypothesis(
            String pathologie,
            List<String> arguments,
            @JsonProperty("elements_a_rechercher") List<String> elementsARechercher) {}

    /** Passage cité. La version est ajoutée par le contrôle, d'après le passage réellement fourni. */
    public record Source(String document, String section, String version) {}
}
