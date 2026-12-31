package com.triagecare.triage.consultation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Revue humaine d'une consultation déjà validée ou référée. */
public record ReviewRequest(
        @NotBlank @Size(max = 100) String actor,
        @Size(max = 2000) String note) {}
