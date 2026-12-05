package com.triagecare.triage.consultation;

import com.triagecare.triage.symptom.SymptomCode;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/**
 * Symptôme saisi pour une consultation. Le libellé est conservé tel qu'il était affiché
 * au moment de la saisie, pour la traçabilité.
 */
@Embeddable
public record SymptomEntry(
        @Enumerated(EnumType.STRING) @Column(name = "code", nullable = false, length = 50) SymptomCode code,
        @Column(name = "label", nullable = false, length = 200) String label,
        @Enumerated(EnumType.STRING) @Column(name = "severity", length = 10) SymptomSeverity severity,
        @Column(name = "free_text", length = 1000) String freeText) {

    public static SymptomEntry of(SymptomCode code, SymptomSeverity severity, String freeText) {
        return new SymptomEntry(code, code.label(), severity, freeText);
    }
}
