package com.triagecare.triage.consultation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Décision humaine enregistrée après l'évaluation clinique. */
public record HumanDecisionRequest(
        @NotBlank @Size(max = 100) String actor) {}
