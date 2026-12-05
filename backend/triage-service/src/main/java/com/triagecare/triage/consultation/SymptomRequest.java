package com.triagecare.triage.consultation;

import com.triagecare.triage.symptom.SymptomCode;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Symptôme choisi dans le catalogue ; {@code OTHER} exige une description en texte libre. */
public record SymptomRequest(
        @NotNull SymptomCode code,
        SymptomSeverity severity,
        @Size(max = 1000) String freeText) {}
