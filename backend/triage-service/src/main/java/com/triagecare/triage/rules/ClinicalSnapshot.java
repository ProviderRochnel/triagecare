package com.triagecare.triage.rules;

import com.triagecare.triage.symptom.SymptomCode;
import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Données cliniques non identifiantes évaluées par les règles de danger :
 * âge au jour de la consultation, symptômes structurés et constantes mesurées.
 * Une constante absente de {@code vitals} n'a pas été mesurée.
 */
public record ClinicalSnapshot(int ageInMonths, Set<SymptomCode> symptoms, Map<VitalSign, BigDecimal> vitals) {

    public ClinicalSnapshot {
        if (ageInMonths < 0) {
            throw new IllegalArgumentException("L'âge ne peut pas être négatif : " + ageInMonths);
        }
        symptoms = Set.copyOf(symptoms);
        vitals = Map.copyOf(vitals);
    }

    public boolean hasSymptom(SymptomCode symptom) {
        return symptoms.contains(symptom);
    }

    public Optional<BigDecimal> vital(VitalSign vitalSign) {
        return Optional.ofNullable(vitals.get(vitalSign));
    }
}
