package com.triagecare.triage.consultation;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import com.triagecare.triage.common.MedicalDisclaimer;
import com.triagecare.triage.patient.Patient;
import com.triagecare.triage.patient.Sex;
import com.triagecare.triage.suggestion.AiSuggestionResponse;
import com.triagecare.triage.symptom.SymptomCategory;
import com.triagecare.triage.symptom.SymptomCode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

/**
 * Consultation renvoyée par l'API. L'indicateur {@code urgentReferral} et les alertes de danger
 * sont placés en tête (RG-01) : un client qui lit la réponse les rencontre avant tout le reste,
 * suggestion de l'IA comprise. {@code aiSuggestion} est la dernière suggestion, {@code null} avant
 * l'évaluation.
 */
@JsonPropertyOrder({"id", "status", "urgentReferral", "dangerAlerts", "aiSuggestion", "patient", "reason",
        "onsetDays", "vitals", "symptoms", "createdAt", "evaluatedAt", "validatedAt", "validatedBy",
        "reviewedAt", "reviewedBy", "reviewNote", "disclaimer"})
public record ConsultationResponse(
        UUID id,
        ConsultationStatus status,
        boolean urgentReferral,
        List<DangerAlertResponse> dangerAlerts,
        AiSuggestionResponse aiSuggestion,
        PatientSummary patient,
        String reason,
        Integer onsetDays,
        VitalSignsDto vitals,
        List<SymptomResponse> symptoms,
        Instant createdAt,
        Instant evaluatedAt,
        String disclaimer,
        Instant validatedAt,
        String validatedBy,
        Instant reviewedAt,
        String reviewedBy,
        String reviewNote) {

    /** Patient tel qu'il était le jour de la consultation : âge en mois révolus à cette date. */
    public record PatientSummary(UUID id, String code, Sex sex, Boolean pregnant, int ageInMonths) {}

    public record SymptomResponse(
            SymptomCode code, String label, SymptomCategory category, SymptomSeverity severity, String freeText) {}

    public record DangerAlertResponse(String ruleId, String ruleVersion, String message, Instant createdAt) {}

    static ConsultationResponse from(Consultation consultation, ZoneId zone, AiSuggestionResponse aiSuggestion) {
        Patient patient = consultation.getPatient();
        LocalDate consultationDate = LocalDate.ofInstant(consultation.getCreatedAt(), zone);
        return new ConsultationResponse(
                consultation.getId(),
                consultation.getStatus(),
                consultation.requiresUrgentReferral(),
                consultation.getDangerAlerts().stream()
                        .map(alert -> new DangerAlertResponse(
                                alert.ruleId(), alert.ruleVersion(), alert.message(), alert.createdAt()))
                        .toList(),
                aiSuggestion,
                new PatientSummary(patient.getId(), patient.getCode(), patient.getSex(), patient.getPregnant(),
                        patient.ageInMonthsOn(consultationDate)),
                consultation.getReason(),
                consultation.getOnsetDays(),
                VitalSignsDto.from(consultation.getVitals()),
                consultation.getSymptoms().stream()
                        .map(symptom -> new SymptomResponse(symptom.code(), symptom.label(),
                                symptom.code().category(), symptom.severity(), symptom.freeText()))
                        .toList(),
                consultation.getCreatedAt(),
                consultation.getEvaluatedAt(),
                MedicalDisclaimer.TEXT,
                consultation.getValidatedAt(),
                consultation.getValidatedBy(),
                consultation.getReviewedAt(),
                consultation.getReviewedBy(),
                consultation.getReviewNote());
    }
}
