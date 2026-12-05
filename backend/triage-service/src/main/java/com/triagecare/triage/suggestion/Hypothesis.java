package com.triagecare.triage.suggestion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/** Hypothèse de pathologie, avec les clés JSON du cahier des charges. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Hypothesis(
        String pathologie,
        List<String> arguments,
        @JsonProperty("elements_a_rechercher") List<String> elementsARechercher) {}
