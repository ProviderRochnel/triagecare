package com.triagecare.triage.consultation;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;

/**
 * Constantes échangées avec l'API, toutes facultatives. Les bornes rejettent les erreurs de saisie
 * manifestes (valeurs physiologiquement impossibles), pas les valeurs anormales : celles-ci doivent
 * au contraire atteindre les règles de danger.
 */
public record VitalSignsDto(
        @DecimalMin("25.0") @DecimalMax("45.0") @Digits(integer = 2, fraction = 1) BigDecimal temperatureC,
        @Min(20) @Max(300) Integer heartRate,
        @Min(5) @Max(150) Integer respiratoryRate,
        @Min(40) @Max(100) Integer spo2,
        @Min(40) @Max(300) Integer systolicBp,
        @Min(20) @Max(200) Integer diastolicBp,
        @DecimalMin("0.10") @DecimalMax("10.00") @Digits(integer = 2, fraction = 2) BigDecimal glucoseGPerL) {

    static VitalSignsDto from(VitalSigns vitals) {
        return new VitalSignsDto(vitals.temperatureC(), vitals.heartRate(), vitals.respiratoryRate(), vitals.spo2(),
                vitals.systolicBp(), vitals.diastolicBp(), vitals.glucoseGPerL());
    }

    VitalSigns toVitalSigns() {
        return new VitalSigns(temperatureC, heartRate, respiratoryRate, spo2, systolicBp, diastolicBp, glucoseGPerL);
    }
}
