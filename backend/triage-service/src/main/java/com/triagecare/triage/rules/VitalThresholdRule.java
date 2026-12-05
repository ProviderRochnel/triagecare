package com.triagecare.triage.rules;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Règle de seuil sur une constante, paramétrée par le médecin référent (RG-03).
 * L'alerte se déclenche si la valeur mesurée est strictement inférieure à {@code alertBelow}
 * ou strictement supérieure à {@code alertAbove}. Une constante non mesurée ne déclenche rien.
 *
 * @param minAgeMonths borne d'âge incluse, {@code null} pour ne pas limiter
 * @param maxAgeMonthsExclusive borne d'âge exclue, {@code null} pour ne pas limiter
 */
public record VitalThresholdRule(
        String id,
        String version,
        VitalSign vital,
        BigDecimal alertBelow,
        BigDecimal alertAbove,
        Integer minAgeMonths,
        Integer maxAgeMonthsExclusive,
        String message) implements DangerRule {

    public VitalThresholdRule {
        requireText(id, "identifiant", id);
        requireText(version, "version", id);
        requireText(message, "message", id);
        if (vital == null) {
            throw new IllegalArgumentException("Règle " + id + " : constante manquante");
        }
        if (alertBelow == null && alertAbove == null) {
            throw new IllegalArgumentException("Règle " + id + " : au moins un seuil est requis");
        }
        if (alertBelow != null && alertAbove != null && alertBelow.compareTo(alertAbove) > 0) {
            throw new IllegalArgumentException("Règle " + id + " : le seuil bas dépasse le seuil haut");
        }
    }

    @Override
    public Optional<DangerSignal> evaluate(ClinicalSnapshot snapshot) {
        if (!appliesToAge(snapshot.ageInMonths())) {
            return Optional.empty();
        }
        return snapshot.vital(vital)
                .filter(this::isOutOfRange)
                .map(value -> new DangerSignal(id, version, message + " — mesure : " + format(value)));
    }

    private boolean appliesToAge(int ageInMonths) {
        boolean oldEnough = minAgeMonths == null || ageInMonths >= minAgeMonths;
        boolean youngEnough = maxAgeMonthsExclusive == null || ageInMonths < maxAgeMonthsExclusive;
        return oldEnough && youngEnough;
    }

    private boolean isOutOfRange(BigDecimal value) {
        boolean tooLow = alertBelow != null && value.compareTo(alertBelow) < 0;
        boolean tooHigh = alertAbove != null && value.compareTo(alertAbove) > 0;
        return tooLow || tooHigh;
    }

    /** Format français : virgule décimale, unité séparée par une espace. */
    private String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString().replace('.', ',') + " " + vital.unit();
    }

    private static void requireText(String value, String field, String ruleId) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Règle " + ruleId + " : " + field + " manquant");
        }
    }
}
