package com.triagecare.triage.patient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.triagecare.triage.common.DomainException;
import com.triagecare.triage.common.ErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PatientTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Test
    void computesTheAgeInCompletedMonthsOnAGivenDate() {
        Patient patient = patient(LocalDate.of(2024, 3, 15), Sex.MALE, null);

        assertThat(patient.ageInMonthsOn(LocalDate.of(2026, 3, 14))).isEqualTo(23);
        assertThat(patient.ageInMonthsOn(LocalDate.of(2026, 3, 15))).isEqualTo(24);
    }

    @Test
    void neverReturnsANegativeAge() {
        Patient patient = patient(LocalDate.of(2026, 12, 1), Sex.FEMALE, null);

        assertThat(patient.ageInMonthsOn(LocalDate.of(2026, 11, 1))).isZero();
    }

    @Test
    void estimatesTheBirthDateFromADeclaredAge() {
        assertThat(Patient.estimateBirthDate(LocalDate.of(2026, 12, 5), 3, 6))
                .isEqualTo(LocalDate.of(2023, 6, 5));
    }

    @Test
    void refusesAPregnancyForAMalePatient() {
        assertThatThrownBy(() -> patient(LocalDate.of(1990, 1, 1), Sex.MALE, true))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.code()).isEqualTo(ErrorCode.PREGNANCY_REQUIRES_FEMALE));
    }

    @Test
    void acceptsAPregnancyForAFemalePatient() {
        assertThat(patient(LocalDate.of(1995, 1, 1), Sex.FEMALE, true).getPregnant()).isTrue();
    }

    private static Patient patient(LocalDate birthDate, Sex sex, Boolean pregnant) {
        return new Patient("P-000001", birthDate, false, sex, pregnant, null, null, null, NOW);
    }
}
