package com.triagecare.triage.rules;

/** Constantes sur lesquelles une règle de seuil peut porter, avec leur unité d'affichage. */
public enum VitalSign {
    TEMPERATURE("Température", "°C"),
    HEART_RATE("Fréquence cardiaque", "/min"),
    RESPIRATORY_RATE("Fréquence respiratoire", "/min"),
    SPO2("SpO2", "%"),
    SYSTOLIC_BP("Pression artérielle systolique", "mmHg"),
    DIASTOLIC_BP("Pression artérielle diastolique", "mmHg"),
    GLUCOSE("Glycémie", "g/L");

    private final String label;
    private final String unit;

    VitalSign(String label, String unit) {
        this.label = label;
        this.unit = unit;
    }

    public String label() {
        return label;
    }

    public String unit() {
        return unit;
    }
}
