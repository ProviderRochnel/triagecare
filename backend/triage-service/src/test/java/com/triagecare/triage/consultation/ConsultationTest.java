package com.triagecare.triage.consultation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.triagecare.triage.common.DomainException;
import com.triagecare.triage.common.ErrorCode;
import com.triagecare.triage.patient.Patient;
import com.triagecare.triage.patient.Sex;
import com.triagecare.triage.rules.ClinicalSnapshot;
import com.triagecare.triage.rules.DangerSignal;
import com.triagecare.triage.rules.VitalSign;
import com.triagecare.triage.symptom.SymptomCode;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConsultationTest {

    private static final Instant CREATED_AT = Instant.parse("2026-12-05T10:00:00Z");
    private static final Instant EVALUATED_AT = Instant.parse("2026-12-05T10:05:00Z");

    private final Patient twoYearOldChild = new Patient(
            "P-000001", LocalDate.of(2024, 12, 5), false, Sex.FEMALE, null, null, null, null, CREATED_AT);

    @Test
    void startsAsADraftWithoutAlerts() {
        Consultation consultation = consultation(VitalSigns.EMPTY);

        assertThat(consultation.getStatus()).isEqualTo(ConsultationStatus.BROUILLON);
        assertThat(consultation.getDangerAlerts()).isEmpty();
        assertThat(consultation.requiresUrgentReferral()).isFalse();
        assertThat(consultation.getEvaluatedAt()).isNull();
    }

    @Test
    void buildsANonIdentifyingClinicalSnapshotAtTheConsultationDate() {
        VitalSigns vitals = new VitalSigns(new BigDecimal("38.5"), null, 40, 92, null, null, null);

        ClinicalSnapshot snapshot = consultation(vitals).toClinicalSnapshot(ZoneOffset.UTC);

        assertThat(snapshot.ageInMonths()).isEqualTo(24);
        assertThat(snapshot.symptoms()).containsExactly(SymptomCode.CONVULSIONS);
        assertThat(snapshot.vitals()).containsOnlyKeys(
                VitalSign.TEMPERATURE, VitalSign.RESPIRATORY_RATE, VitalSign.SPO2);
        assertThat(snapshot.vital(VitalSign.SPO2)).contains(new BigDecimal("92"));
    }

    @Test
    void recordsTheAlertsOfTheEvaluationAndAwaitsValidation() {
        Consultation consultation = consultation(VitalSigns.EMPTY);

        consultation.recordEvaluation(
                List.of(new DangerSignal("PCIME-SG-03", "1", "Signe général de danger (PCIME) : convulsions")),
                EVALUATED_AT);

        assertThat(consultation.getStatus()).isEqualTo(ConsultationStatus.EN_ATTENTE_VALIDATION);
        assertThat(consultation.getEvaluatedAt()).isEqualTo(EVALUATED_AT);
        assertThat(consultation.requiresUrgentReferral()).isTrue();
        assertThat(consultation.getDangerAlerts()).containsExactly(new DangerAlert(
                "PCIME-SG-03", "1", "Signe général de danger (PCIME) : convulsions", EVALUATED_AT));
    }

    @Test
    void cannotBeEvaluatedTwice() {
        Consultation consultation = consultation(VitalSigns.EMPTY);
        consultation.recordEvaluation(List.of(), EVALUATED_AT);

        assertThatThrownBy(() -> consultation.recordEvaluation(List.of(), EVALUATED_AT))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
    }

    @Test
    void doesNotLetAnyoneAlterItsAlertsFromOutside() {
        Consultation consultation = consultation(VitalSigns.EMPTY);
        consultation.recordEvaluation(List.of(new DangerSignal("R", "1", "m")), EVALUATED_AT);

        assertThatThrownBy(() -> consultation.getDangerAlerts().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> consultation.getSymptoms().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void requiresHumanValidationBeforeClosure() {
        Consultation consultation = consultation(VitalSigns.EMPTY);

        consultation.recordEvaluation(List.of(), EVALUATED_AT);
        consultation.validate("Dr. Démo", Instant.parse("2026-12-05T10:10:00Z"));

        assertThat(consultation.getStatus()).isEqualTo(ConsultationStatus.VALIDEE);
        assertThat(consultation.getValidatedBy()).isEqualTo("Dr. Démo");
        assertThat(consultation.getValidatedAt()).isEqualTo(Instant.parse("2026-12-05T10:10:00Z"));
        assertThat(consultation.getClosedAt()).isEqualTo(Instant.parse("2026-12-05T10:10:00Z"));
        assertThat(consultation.isClosed()).isTrue();
    }

    @Test
    void validatesUrgentReferralsWithTheHumanDecision() {
        Consultation consultation = consultation(VitalSigns.EMPTY);

        consultation.recordEvaluation(
                List.of(new DangerSignal("PCIME-SG-03", "1", "Convulsions")),
                EVALUATED_AT);
        consultation.referUrgently("Dr. Démo", Instant.parse("2026-12-05T10:12:00Z"));

        assertThat(consultation.getStatus()).isEqualTo(ConsultationStatus.REFEREE_URGENCE);
        assertThat(consultation.getValidatedBy()).isEqualTo("Dr. Démo");
        assertThat(consultation.getClosedAt()).isNotNull();
    }

    @Test
    void cannotValidateOrReviewADraft() {
        Consultation consultation = consultation(VitalSigns.EMPTY);

        assertThatThrownBy(() -> consultation.validate("Dr. Démo", EVALUATED_AT))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
        assertThatThrownBy(() -> consultation.review("Nouvelle analyse", "Dr. Démo", EVALUATED_AT))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCode.INVALID_STATUS_TRANSITION));
    }

    @Test
    void movesAClosedConsultationToReview() {
        Consultation consultation = consultation(VitalSigns.EMPTY);
        consultation.recordEvaluation(List.of(), EVALUATED_AT);
        consultation.validate("Dr. Démo", Instant.parse("2026-12-05T10:10:00Z"));

        consultation.review("Évolution à surveiller", "Dr. Relecteur",
                Instant.parse("2026-12-06T09:00:00Z"));

        assertThat(consultation.getStatus()).isEqualTo(ConsultationStatus.REVUE);
        assertThat(consultation.getReviewNote()).isEqualTo("Évolution à surveiller");
        assertThat(consultation.getReviewedBy()).isEqualTo("Dr. Relecteur");
        assertThat(consultation.getReviewedAt()).isEqualTo(Instant.parse("2026-12-06T09:00:00Z"));
    }

    private Consultation consultation(VitalSigns vitals) {
        return new Consultation(
                twoYearOldChild,
                "Fièvre et convulsions",
                2,
                vitals,
                List.of(SymptomEntry.of(SymptomCode.CONVULSIONS, SymptomSeverity.SEVERE, null)),
                CREATED_AT);
    }
}
