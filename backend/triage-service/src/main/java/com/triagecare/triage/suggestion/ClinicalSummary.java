package com.triagecare.triage.suggestion;

import java.math.BigDecimal;
import java.util.List;

/**
 * Résumé clinique envoyé à l'ai-service (RG-08). Il ne contient que des données non identifiantes :
 * ni identifiant, ni code patient, ni motif, ni texte libre, ni antécédents. Ce type est le seul
 * contenu de la requête : ce qu'il ne prévoit pas ne peut pas partir vers le LLM.
 */
public record ClinicalSummary(
        int ageInMonths,
        String sex,
        Boolean pregnant,
        Integer onsetDays,
        Vitals vitals,
        List<Symptom> symptoms,
        List<Alert> dangerAlerts) {

    public ClinicalSummary {
        symptoms = List.copyOf(symptoms);
        dangerAlerts = List.copyOf(dangerAlerts);
    }

    public record Vitals(
            BigDecimal temperatureC,
            Integer heartRate,
            Integer respiratoryRate,
            Integer spo2,
            Integer systolicBp,
            Integer diastolicBp,
            BigDecimal glucoseGPerL) {}

    /** Symptôme du catalogue : code, libellé et intensité, jamais le texte libre. */
    public record Symptom(String code, String label, String severity) {}

    /** Alerte levée par les règles de danger, transmise pour que l'IA en tienne compte. */
    public record Alert(String ruleId, String message) {}
}
