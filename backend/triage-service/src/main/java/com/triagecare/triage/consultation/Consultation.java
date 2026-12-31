package com.triagecare.triage.consultation;

import com.triagecare.triage.common.DomainException;
import com.triagecare.triage.common.ErrorCode;
import com.triagecare.triage.patient.Patient;
import com.triagecare.triage.rules.ClinicalSnapshot;
import com.triagecare.triage.rules.DangerSignal;
import com.triagecare.triage.suggestion.ClinicalSummary;
import com.triagecare.triage.symptom.SymptomCode;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Consultation (F-04) : motif, constantes, symptômes et, après évaluation, alertes de danger.
 * Les changements de statut passent tous par {@link ConsultationStatus#canTransitionTo} (RG-07).
 */
@Entity
@Table(name = "consultation")
public class Consultation {

    @Id
    private UUID id;

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "onset_days")
    private Integer onsetDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ConsultationStatus status;

    @Embedded
    private VitalSigns vitals;

    @ElementCollection
    @CollectionTable(name = "symptom_entry", joinColumns = @JoinColumn(name = "consultation_id"))
    @OrderColumn(name = "position")
    private List<SymptomEntry> symptoms = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "danger_alert", joinColumns = @JoinColumn(name = "consultation_id"))
    @OrderColumn(name = "position")
    private List<DangerAlert> dangerAlerts = new ArrayList<>();

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "evaluated_at")
    private Instant evaluatedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "validated_at")
    private Instant validatedAt;

    @Column(name = "validated_by", length = 100)
    private String validatedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "reviewed_by", length = 100)
    private String reviewedBy;

    @Column(name = "review_note", length = 2000)
    private String reviewNote;

    protected Consultation() {
        // JPA
    }

    public Consultation(
            Patient patient,
            String reason,
            Integer onsetDays,
            VitalSigns vitals,
            List<SymptomEntry> symptoms,
            Instant createdAt) {
        this.id = UUID.randomUUID();
        this.patient = patient;
        this.reason = reason;
        this.onsetDays = onsetDays;
        this.vitals = vitals;
        this.symptoms.addAll(symptoms);
        this.status = ConsultationStatus.BROUILLON;
        this.createdAt = createdAt;
    }

    /** Données non identifiantes soumises aux règles de danger : âge au jour de la consultation. */
    public ClinicalSnapshot toClinicalSnapshot(ZoneId zone) {
        LocalDate consultationDate = LocalDate.ofInstant(createdAt, zone);
        Set<SymptomCode> codes = symptoms.stream().map(SymptomEntry::code).collect(Collectors.toSet());
        return new ClinicalSnapshot(patient.ageInMonthsOn(consultationDate), codes, getVitals().measured());
    }

    /**
     * Résumé transmis à l'IA (RG-08) : âge, sexe, grossesse, durée d'évolution, constantes, symptômes
     * du catalogue et alertes déjà levées. Le motif, les textes libres, le code et les antécédents du
     * patient ne sont jamais repris.
     */
    public ClinicalSummary toClinicalSummary(ZoneId zone) {
        LocalDate consultationDate = LocalDate.ofInstant(createdAt, zone);
        VitalSigns measured = getVitals();
        return new ClinicalSummary(
                patient.ageInMonthsOn(consultationDate),
                patient.getSex().name(),
                patient.getPregnant(),
                onsetDays,
                new ClinicalSummary.Vitals(measured.temperatureC(), measured.heartRate(), measured.respiratoryRate(),
                        measured.spo2(), measured.systolicBp(), measured.diastolicBp(), measured.glucoseGPerL()),
                symptoms.stream()
                        .map(symptom -> new ClinicalSummary.Symptom(symptom.code().name(), symptom.label(),
                                symptom.severity() == null ? null : symptom.severity().name()))
                        .toList(),
                dangerAlerts.stream()
                        .map(alert -> new ClinicalSummary.Alert(alert.ruleId(), alert.message()))
                        .toList());
    }

    /**
     * Enregistre le résultat des règles de danger : seule voie de création des alertes (RG-02).
     * La consultation passe alors en attente de validation par le soignant.
     */
    public void recordEvaluation(List<DangerSignal> signals, Instant evaluatedAt) {
        transitionTo(ConsultationStatus.EN_ATTENTE_VALIDATION);
        for (DangerSignal signal : signals) {
            dangerAlerts.add(new DangerAlert(signal.ruleId(), signal.ruleVersion(), signal.message(), evaluatedAt));
        }
        this.evaluatedAt = evaluatedAt;
    }

    /** Validation humaine obligatoire pour une consultation sans alerte de danger. */
    public void validate(String actor, Instant validatedAt) {
        if (requiresUrgentReferral()) {
            throw new DomainException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Une consultation avec alerte de danger doit être référée en urgence.");
        }
        transitionTo(ConsultationStatus.VALIDEE);
        validateFields(actor, validatedAt);
        this.closedAt = validatedAt;
    }

    /** Décision humaine obligatoire pour une consultation avec alerte de danger. */
    public void referUrgently(String actor, Instant referredAt) {
        if (!requiresUrgentReferral()) {
            throw new DomainException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Une consultation sans alerte de danger ne peut pas être référée en urgence.");
        }
        transitionTo(ConsultationStatus.REFEREE_URGENCE);
        validateFields(actor, referredAt);
        this.closedAt = referredAt;
    }

    /** Reprise d'une consultation déjà validée ou référée pour une revue médicale. */
    public void review(String note, String actor, Instant reviewedAt) {
        transitionTo(ConsultationStatus.REVUE);
        this.reviewNote = note == null ? null : note.strip();
        this.reviewedBy = actor.strip();
        this.reviewedAt = reviewedAt;
    }

    private void validateFields(String actor, Instant decisionAt) {
        if (actor == null || actor.isBlank()) {
            throw new DomainException(ErrorCode.VALIDATION_ERROR,
                    "L'identité du soignant ayant pris la décision est obligatoire.");
        }
        this.validatedBy = actor.strip();
        this.validatedAt = decisionAt;
    }

    public boolean requiresUrgentReferral() {
        return !dangerAlerts.isEmpty();
    }

    private void transitionTo(ConsultationStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new DomainException(ErrorCode.INVALID_STATUS_TRANSITION,
                    "Une consultation au statut " + status + " ne peut pas passer au statut " + target + ".");
        }
        this.status = target;
    }

    public UUID getId() {
        return id;
    }

    public Patient getPatient() {
        return patient;
    }

    public String getReason() {
        return reason;
    }

    public Integer getOnsetDays() {
        return onsetDays;
    }

    public ConsultationStatus getStatus() {
        return status;
    }

    /** Hibernate renvoie {@code null} quand aucune constante n'a été saisie. */
    public VitalSigns getVitals() {
        return vitals == null ? VitalSigns.EMPTY : vitals;
    }

    public List<SymptomEntry> getSymptoms() {
        return Collections.unmodifiableList(symptoms);
    }

    public List<DangerAlert> getDangerAlerts() {
        return Collections.unmodifiableList(dangerAlerts);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getEvaluatedAt() {
        return evaluatedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public Instant getValidatedAt() {
        return validatedAt;
    }

    public String getValidatedBy() {
        return validatedBy;
    }

    public Instant getReviewedAt() {
        return reviewedAt;
    }

    public String getReviewedBy() {
        return reviewedBy;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public boolean isClosed() {
        return status.isClosed();
    }
}
