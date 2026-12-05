package com.triagecare.triage.patient;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Création d'une fiche patient (F-03). L'âge est donné soit par la date de naissance, soit par
 * un âge déclaré en années et/ou mois révolus (date de naissance alors estimée), jamais les deux.
 */
public record CreatePatientRequest(
        LocalDate birthDate,
        @Min(0) @Max(PatientService.MAX_AGE_YEARS) Integer ageYears,
        @Min(0) @Max(11) Integer ageMonths,
        @NotNull Sex sex,
        Boolean pregnant,
        @DecimalMin("0.3") @DecimalMax("400") @Digits(integer = 3, fraction = 2) BigDecimal weightKg,
        @Size(max = 2000) String medicalHistory,
        @Size(max = 2000) String allergies) {

    boolean hasDeclaredAge() {
        return ageYears != null || ageMonths != null;
    }
}
