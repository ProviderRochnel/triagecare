package com.triagecare.ai.suggestion;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

/**
 * Résumé clinique non identifiant d'une consultation (RG-08) : âge, sexe, constantes, symptômes
 * et alertes déjà levées. Ce contrat ne prévoit volontairement aucun champ pour un nom, un code
 * patient, un identifiant ou un texte libre : toute propriété de ce type envoyée par erreur est
 * ignorée et n'atteint jamais le LLM.
 */
public record SuggestionRequest(
        @NotNull @Min(0) @Max(1800) Integer ageInMonths,
        @NotNull Sex sex,
        Boolean pregnant,
        @Min(0) @Max(3650) Integer onsetDays,
        @Valid Vitals vitals,
        @NotNull @Size(max = 40) List<@NotNull @Valid Symptom> symptoms,
        @NotNull @Size(max = 20) List<@NotNull @Valid DangerAlert> dangerAlerts) {

    public enum Sex {
        FEMALE,
        MALE
    }

    public enum Severity {
        MILD,
        MODERATE,
        SEVERE
    }

    public record Vitals(
            BigDecimal temperatureC,
            Integer heartRate,
            Integer respiratoryRate,
            Integer spo2,
            Integer systolicBp,
            Integer diastolicBp,
            BigDecimal glucoseGPerL) {}

    /** Symptôme du catalogue : code et libellé affiché, sans le texte libre éventuel. */
    public record Symptom(@NotBlank @Size(max = 50) String code, @NotBlank @Size(max = 200) String label,
            Severity severity) {}

    /** Alerte levée par les règles de danger du triage-service. */
    public record DangerAlert(@NotBlank @Size(max = 50) String ruleId, @NotBlank @Size(max = 500) String message) {}
}
