package com.triagecare.triage.consultation;

import com.triagecare.triage.common.DomainException;
import com.triagecare.triage.common.ErrorCode;
import com.triagecare.triage.patient.Patient;
import com.triagecare.triage.patient.PatientRepository;
import com.triagecare.triage.patient.PatientService;
import com.triagecare.triage.rules.DangerRulesEngine;
import com.triagecare.triage.rules.DangerSignal;
import com.triagecare.triage.symptom.SymptomCode;
import java.time.Clock;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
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
    private final Clock clock;

    ConsultationService(
            ConsultationRepository consultations,
            PatientRepository patients,
            DangerRulesEngine dangerRules,
            Clock clock) {
        this.consultations = consultations;
        this.patients = patients;
        this.dangerRules = dangerRules;
        this.clock = clock;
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
        return ConsultationResponse.from(consultation, clock.getZone());
    }

    @Transactional(readOnly = true)
    public ConsultationResponse get(UUID id) {
        return ConsultationResponse.from(require(id), clock.getZone());
    }

    /**
     * Applique les règles de danger (RG-01, RG-02) et place la consultation en attente de validation.
     * Une consultation n'est évaluée qu'une fois : ses alertes ne peuvent plus être modifiées ensuite.
     */
    public ConsultationResponse evaluate(UUID id) {
        Consultation consultation = require(id);
        List<DangerSignal> signals = dangerRules.evaluate(consultation.toClinicalSnapshot(clock.getZone()));
        consultation.recordEvaluation(signals, clock.instant());
        LOG.info("Consultation {} évaluée : {} alerte(s) de danger {}", id, signals.size(),
                signals.stream().map(DangerSignal::ruleId).toList());
        return ConsultationResponse.from(consultation, clock.getZone());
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
