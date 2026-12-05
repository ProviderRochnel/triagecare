package com.triagecare.triage.consultation;

import com.triagecare.triage.rules.VitalSign;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

/** Constantes saisies lors de la consultation (F-04). Chaque valeur est facultative. */
@Embeddable
public record VitalSigns(
        @Column(name = "temperature_c", precision = 4, scale = 1) BigDecimal temperatureC,
        @Column(name = "heart_rate") Integer heartRate,
        @Column(name = "respiratory_rate") Integer respiratoryRate,
        @Column(name = "spo2") Integer spo2,
        @Column(name = "systolic_bp") Integer systolicBp,
        @Column(name = "diastolic_bp") Integer diastolicBp,
        @Column(name = "glucose_g_per_l", precision = 4, scale = 2) BigDecimal glucoseGPerL) {

    public static final VitalSigns EMPTY = new VitalSigns(null, null, null, null, null, null, null);

    /** Constantes réellement mesurées, pour les règles de danger. */
    public Map<VitalSign, BigDecimal> measured() {
        Map<VitalSign, BigDecimal> values = new EnumMap<>(VitalSign.class);
        putIfPresent(values, VitalSign.TEMPERATURE, temperatureC);
        putIfPresent(values, VitalSign.HEART_RATE, heartRate);
        putIfPresent(values, VitalSign.RESPIRATORY_RATE, respiratoryRate);
        putIfPresent(values, VitalSign.SPO2, spo2);
        putIfPresent(values, VitalSign.SYSTOLIC_BP, systolicBp);
        putIfPresent(values, VitalSign.DIASTOLIC_BP, diastolicBp);
        putIfPresent(values, VitalSign.GLUCOSE, glucoseGPerL);
        return values;
    }

    private static void putIfPresent(Map<VitalSign, BigDecimal> values, VitalSign sign, BigDecimal value) {
        if (value != null) {
            values.put(sign, value);
        }
    }

    private static void putIfPresent(Map<VitalSign, BigDecimal> values, VitalSign sign, Integer value) {
        if (value != null) {
            values.put(sign, BigDecimal.valueOf(value));
        }
    }
}
