package com.triagecare.triage.suggestion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Passage de protocole transmis au LLM, conservé pour la traçabilité (RG-06). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PassageReference(String document, String version, String section, double similarity) {}
