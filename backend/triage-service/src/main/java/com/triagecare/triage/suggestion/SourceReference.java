package com.triagecare.triage.suggestion;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Source citée par une suggestion : document, section et version du protocole (RG-04). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SourceReference(String document, String section, String version) {}
