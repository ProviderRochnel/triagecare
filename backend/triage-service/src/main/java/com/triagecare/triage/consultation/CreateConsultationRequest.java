package com.triagecare.triage.consultation;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Saisie d'une consultation (F-04) : motif, durée d'évolution, constantes et symptômes structurés. */
public record CreateConsultationRequest(
        @NotNull UUID patientId,
        @NotBlank @Size(max = 500) String reason,
        @Min(0) @Max(3650) Integer onsetDays,
        @Valid VitalSignsDto vitals,
        @Size(max = 40) List<@NotNull @Valid SymptomRequest> symptoms) {}
