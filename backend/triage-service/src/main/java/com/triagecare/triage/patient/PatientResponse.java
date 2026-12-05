package com.triagecare.triage.patient;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Fiche patient renvoyée par l'API, avec l'âge en mois révolus au jour de la requête. */
public record PatientResponse(
        UUID id,
        String code,
        LocalDate birthDate,
        boolean birthDateEstimated,
        int ageInMonths,
        Sex sex,
        Boolean pregnant,
        BigDecimal weightKg,
        String medicalHistory,
        String allergies,
        Instant createdAt) {

    static PatientResponse from(Patient patient, LocalDate today) {
        return new PatientResponse(
                patient.getId(),
                patient.getCode(),
                patient.getBirthDate(),
                patient.isBirthDateEstimated(),
                patient.ageInMonthsOn(today),
                patient.getSex(),
                patient.getPregnant(),
                patient.getWeightKg(),
                patient.getMedicalHistory(),
                patient.getAllergies(),
                patient.getCreatedAt());
    }
}
