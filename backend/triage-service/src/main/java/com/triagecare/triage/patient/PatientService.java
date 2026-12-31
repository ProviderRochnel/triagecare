package com.triagecare.triage.patient;

import com.triagecare.triage.common.DomainException;
import com.triagecare.triage.common.ErrorCode;
import com.triagecare.triage.common.PageResponse;
import com.triagecare.triage.audit.AuditService;
import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PatientService {

    static final int MAX_AGE_YEARS = 130;

    private static final Sort MOST_RECENT_FIRST = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("code"));

    private final PatientRepository patients;
    private final Clock clock;
    private final AuditService audit;

    PatientService(PatientRepository patients, Clock clock, AuditService audit) {
        this.patients = patients;
        this.clock = clock;
        this.audit = audit;
    }

    public PatientResponse create(CreatePatientRequest request) {
        LocalDate today = LocalDate.now(clock);
        boolean estimated = request.birthDate() == null;
        LocalDate birthDate = resolveBirthDate(request, today);
        Patient patient = new Patient(
                "P-%06d".formatted(patients.nextCodeNumber()),
                birthDate,
                estimated,
                request.sex(),
                request.pregnant(),
                request.weightKg(),
                blankToNull(request.medicalHistory()),
                blankToNull(request.allergies()),
                clock.instant());
        patients.save(patient);
        audit.record(null, patient.getId(), "PATIENT_CREATED", "SYSTEM",
                Map.of("code", patient.getCode()));
        return PatientResponse.from(patient, today);
    }

    @Transactional(readOnly = true)
    public PatientResponse get(UUID id) {
        return PatientResponse.from(require(id), LocalDate.now(clock));
    }

    /** Patients les plus récents d'abord, filtrés par début de code si {@code codePrefix} est renseigné. */
    @Transactional(readOnly = true)
    public PageResponse<PatientResponse> search(String codePrefix, int page, int size) {
        Pageable pageable = PageRequest.of(
                PageResponse.boundedPage(page), PageResponse.boundedSize(size), MOST_RECENT_FIRST);
        Page<Patient> result = codePrefix == null || codePrefix.isBlank()
                ? patients.findAll(pageable)
                : patients.findByCodeStartingWithIgnoreCase(codePrefix.strip(), pageable);
        LocalDate today = LocalDate.now(clock);
        return PageResponse.from(result, patient -> PatientResponse.from(patient, today));
    }

    private Patient require(UUID id) {
        return patients.findById(id).orElseThrow(() -> notFound(id));
    }

    public static DomainException notFound(UUID id) {
        return new DomainException(ErrorCode.PATIENT_NOT_FOUND, "Aucun patient avec l'identifiant " + id + ".");
    }

    private static LocalDate resolveBirthDate(CreatePatientRequest request, LocalDate today) {
        boolean hasBirthDate = request.birthDate() != null;
        if (hasBirthDate == request.hasDeclaredAge()) {
            throw invalidAge("Indiquez soit la date de naissance, soit l'âge déclaré (années et/ou mois), pas les deux.");
        }
        if (!hasBirthDate) {
            int years = request.ageYears() == null ? 0 : request.ageYears();
            int months = request.ageMonths() == null ? 0 : request.ageMonths();
            return Patient.estimateBirthDate(today, years, months);
        }
        if (request.birthDate().isAfter(today)) {
            throw invalidAge("La date de naissance ne peut pas être dans le futur.");
        }
        if (request.birthDate().isBefore(today.minusYears(MAX_AGE_YEARS))) {
            throw invalidAge("La date de naissance correspond à un âge de plus de " + MAX_AGE_YEARS + " ans.");
        }
        return request.birthDate();
    }

    private static DomainException invalidAge(String message) {
        return new DomainException(ErrorCode.INVALID_PATIENT_AGE, message);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
