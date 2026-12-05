package com.triagecare.triage.consultation;

import static com.triagecare.triage.consultation.ConsultationStatus.BROUILLON;
import static com.triagecare.triage.consultation.ConsultationStatus.EN_ATTENTE_VALIDATION;
import static com.triagecare.triage.consultation.ConsultationStatus.REFEREE_URGENCE;
import static com.triagecare.triage.consultation.ConsultationStatus.REVUE;
import static com.triagecare.triage.consultation.ConsultationStatus.VALIDEE;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Cycle de vie RG-07 : BROUILLON → EN_ATTENTE_VALIDATION → VALIDEE → REVUE,
 * ou EN_ATTENTE_VALIDATION → REFEREE_URGENCE → REVUE.
 */
class ConsultationStatusTest {

    static Stream<Arguments> allowedTransitions() {
        return Stream.of(
                Arguments.of(BROUILLON, Set.of(EN_ATTENTE_VALIDATION)),
                Arguments.of(EN_ATTENTE_VALIDATION, Set.of(VALIDEE, REFEREE_URGENCE)),
                Arguments.of(VALIDEE, Set.of(REVUE)),
                Arguments.of(REFEREE_URGENCE, Set.of(REVUE)),
                Arguments.of(REVUE, Set.of()));
    }

    @ParameterizedTest(name = "{0} → {1}")
    @MethodSource("allowedTransitions")
    void allowsOnlyTheTransitionsOfTheLifecycle(ConsultationStatus from, Set<ConsultationStatus> allowed) {
        for (ConsultationStatus target : ConsultationStatus.values()) {
            assertThat(from.canTransitionTo(target))
                    .as("%s → %s", from, target)
                    .isEqualTo(allowed.contains(target));
        }
    }

    @ParameterizedTest
    @MethodSource("allowedTransitions")
    void aConsultationIsClosedOnlyOnceValidatedOrReferred(ConsultationStatus status, Set<ConsultationStatus> ignored) {
        boolean expectedClosed = EnumSet.of(VALIDEE, REFEREE_URGENCE, REVUE).contains(status);

        assertThat(status.isClosed()).isEqualTo(expectedClosed);
    }
}
