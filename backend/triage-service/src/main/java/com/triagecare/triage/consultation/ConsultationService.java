package com.triagecare.triage.consultation;

import com.triagecare.triage.common.DomainException;
import com.triagecare.triage.common.ErrorCode;
import com.triagecare.triage.audit.AuditService;
import com.triagecare.triage.patient.Patient;
import com.triagecare.triage.patient.PatientRepository;
import com.triagecare.triage.patient.PatientService;
import com.triagecare.triage.rules.DangerRulesEngine;
import com.triagecare.triage.rules.DangerSignal;
import com.triagecare.triage.suggestion.AiSuggestionService;
import com.triagecare.triage.suggestion.ClinicalSummary;
import com.triagecare.triage.symptom.SymptomCode;
import java.time.Clock;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ConsultationService {

    private static final Logger LOG = LoggerFactory.getLogger(ConsultationService.class);

    private final ConsultationRepository consultations;
    private final PatientRepository patients;
    private final DangerRulesEngine dangerRules;
    private final AiSuggestionService suggestions;
    private final Clock clock;
    private final AuditService audit;

    ConsultationService(
            ConsultationRepository consultations,
            PatientRepository patients,
            DangerRulesEngine dangerRules,
            AiSuggestionService suggestions,
            Clock clock,
            AuditService audit) {
        this.consultations = consultations;
        this.patients = patients;
        this.dangerRules = dangerRules;
        this.suggestions = suggestions;
        this.clock = clock;
        this.audit = audit;
    }

    /** Enregistre la consultation au statut brouillon, sans l'évaluer. */
    public ConsultationResponse create(CreateConsultationRequest request) {
        Patient patient = patients.findById(request.patientId())
                .orElseThrow(() -> PatientService.notFound(request.patientId()));
        VitalSigns vitals = request.vitals() == null ? VitalSigns.EMPTY : request.vitals().toVitalSigns();
        checkBloodPressure(vitals);
        Consultation consultation = new Consultation(
                patient,
                request.reason().strip(),
                request.onsetDays(),
                vitals,
                toSymptoms(request.symptoms()),
                clock.instant());
        consultations.save(consultation);
        audit.record(consultation.getId(), patient.getId(), "CONSULTATION_CREATED", "SYSTEM",
                Map.of("status", consultation.getStatus().name()));
        return ConsultationResponse.from(consultation, clock.getZone(), null);
    }

    @Transactional(readOnly = true)
    public ConsultationResponse get(UUID id) {
        return ConsultationResponse.from(require(id), clock.getZone(), suggestions.latestFor(id));
    }

    /**
     * Applique les règles de danger (RG-01, RG-02) et place la consultation en attente de validation.
     * Une consultation n'est évaluée qu'une fois : ses alertes ne peuvent plus être modifiées ensuite.
     *
     * @return le résumé non identifiant à soumettre à l'IA, alertes comprises
     */
    public ClinicalSummary applyDangerRules(UUID id) {
        Consultation consultation = require(id);
        List<DangerSignal> signals = dangerRules.evaluate(consultation.toClinicalSnapshot(clock.getZone()));
        consultation.recordEvaluation(signals, clock.instant());
        audit.record(id, consultation.getPatient().getId(), "CONSULTATION_EVALUATED", "SYSTEM",
                Map.of("alertCount", signals.size()));
        LOG.info("Consultation {} évaluée : {} alerte(s) de danger {}", id, signals.size(),
                signals.stream().map(DangerSignal::ruleId).toList());
        return consultation.toClinicalSummary(clock.getZone());
    }

    /** Résumé pour une nouvelle demande de suggestion, possible entre l'évaluation et la validation. */
    @Transactional(readOnly = true)
    public ClinicalSummary summaryForNewSuggestion(UUID id) {
        Consultation consultation = require(id);
        if (consultation.getStatus() != ConsultationStatus.EN_ATTENTE_VALIDATION) {
            throw new DomainException(ErrorCode.SUGGESTION_NOT_ALLOWED,
                    "Une suggestion ne peut être demandée que pour une consultation évaluée, en attente de "
                            + "validation (statut actuel : " + consultation.getStatus() + ").");
        }
        return consultation.toClinicalSummary(clock.getZone());
    }

    public ConsultationResponse validate(UUID id, HumanDecisionRequest request) {
        Consultation consultation = require(id);
        consultation.validate(request.actor(), clock.instant());
        consultations.save(consultation);
        audit.record(id, consultation.getPatient().getId(), "CONSULTATION_VALIDATED", request.actor(),
                Map.of("status", consultation.getStatus().name()));
        return ConsultationResponse.from(consultation, clock.getZone(), suggestions.latestFor(id));
    }

    public ConsultationResponse referUrgently(UUID id, HumanDecisionRequest request) {
        Consultation consultation = require(id);
        consultation.referUrgently(request.actor(), clock.instant());
        consultations.save(consultation);
        audit.record(id, consultation.getPatient().getId(), "CONSULTATION_REFERRED_URGENTLY", request.actor(),
                Map.of("status", consultation.getStatus().name()));
        return ConsultationResponse.from(consultation, clock.getZone(), suggestions.latestFor(id));
    }

    public ConsultationResponse review(UUID id, ReviewRequest request) {
        Consultation consultation = require(id);
        consultation.review(request.note(), request.actor(), clock.instant());
        consultations.save(consultation);
        audit.record(id, consultation.getPatient().getId(), "CONSULTATION_REVIEWED", request.actor(),
                Map.of("status", consultation.getStatus().name(),
                        "note", request.note() == null ? "" : request.note()));
        return ConsultationResponse.from(consultation, clock.getZone(), suggestions.latestFor(id));
    }

    private Consultation require(UUID id) {
        return consultations.findById(id).orElseThrow(() -> new DomainException(
                ErrorCode.CONSULTATION_NOT_FOUND, "Aucune consultation avec l'identifiant " + id + "."));
    }

    private static List<SymptomEntry> toSymptoms(List<SymptomRequest> requests) {
        if (requests == null) {
            return List.of();
        }
        Set<SymptomCode> seen = EnumSet.noneOf(SymptomCode.class);
        List<SymptomEntry> entries = new ArrayList<>(requests.size());
        for (SymptomRequest request : requests) {
            String freeText = blankToNull(request.freeText());
            if (request.code() == SymptomCode.OTHER) {
                if (freeText == null) {
                    throw new DomainException(ErrorCode.OTHER_SYMPTOM_REQUIRES_DETAIL,
                            "Le symptôme « " + SymptomCode.OTHER.label() + " » doit être décrit en texte libre.");
                }
            } else if (!seen.add(request.code())) {
                throw new DomainException(ErrorCode.VALIDATION_ERROR,
                        "Le symptôme « " + request.code().label() + " » est saisi plusieurs fois.");
            }
            entries.add(SymptomEntry.of(request.code(), request.severity(), freeText));
        }
        return entries;
    }

    private static void checkBloodPressure(VitalSigns vitals) {
        if (vitals.systolicBp() != null && vitals.diastolicBp() != null
                && vitals.diastolicBp() >= vitals.systolicBp()) {
            throw new DomainException(ErrorCode.VALIDATION_ERROR,
                    "La pression artérielle diastolique doit être inférieure à la systolique.");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
