package com.triagecare.triage.symptom;

/** Regroupement des symptômes pour la saisie guidée (F-04). */
public enum SymptomCategory {
    DANGER_SIGN("Signes généraux de danger"),
    GENERAL("Signes généraux"),
    RESPIRATORY("Respiratoire"),
    DIGESTIVE("Digestif"),
    NEUROLOGICAL("Neurologique"),
    EAR_THROAT("ORL"),
    SKIN("Peau"),
    URINARY("Urinaire"),
    OTHER("Autre");

    private final String label;

    SymptomCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
