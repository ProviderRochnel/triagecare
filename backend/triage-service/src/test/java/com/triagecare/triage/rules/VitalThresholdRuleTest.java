package com.triagecare.triage.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/** Règles de seuil sur les constantes, paramétrables par le médecin référent (RG-03). */
class VitalThresholdRuleTest {

    private static final int ADULT = 30 * 12;

    private static final VitalThresholdRule SPO2_LOW = new VitalThresholdRule(
            "CONST-SPO2-BAS", "1", VitalSign.SPO2, new BigDecimal("90"), null, null, null,
            "Saturation en oxygène basse");

    @Nested
    class AlertBelow {

        @Test
        void raisesAnAlertStrictlyBelowTheThreshold() {
            assertThat(SPO2_LOW.evaluate(withVital(ADULT, VitalSign.SPO2, "89")))
                    .contains(new DangerSignal("CONST-SPO2-BAS", "1",
                            "Saturation en oxygène basse — mesure : 89 %"));
        }

        @Test
        void doesNotRaiseAnAlertAtTheThreshold() {
            assertThat(SPO2_LOW.evaluate(withVital(ADULT, VitalSign.SPO2, "90"))).isEmpty();
        }

        @Test
        void doesNotRaiseAnAlertWhenTheVitalSignWasNotMeasured() {
            assertThat(SPO2_LOW.evaluate(new ClinicalSnapshot(ADULT, Set.of(), Map.of()))).isEmpty();
        }
    }

    @Nested
    class AlertAbove {

        private final VitalThresholdRule fastHeartRate = new VitalThresholdRule(
                "TEST-FC-HAUTE", "2", VitalSign.HEART_RATE, null, new BigDecimal("150"), null, null,
                "Fréquence cardiaque élevée");

        @Test
        void raisesAnAlertStrictlyAboveTheThreshold() {
            assertThat(fastHeartRate.evaluate(withVital(ADULT, VitalSign.HEART_RATE, "151")))
                    .contains(new DangerSignal("TEST-FC-HAUTE", "2",
                            "Fréquence cardiaque élevée — mesure : 151 /min"));
        }

        @Test
        void doesNotRaiseAnAlertAtTheThreshold() {
            assertThat(fastHeartRate.evaluate(withVital(ADULT, VitalSign.HEART_RATE, "150"))).isEmpty();
        }
    }

    @Test
    void canCheckBothBoundsOfANormalRange() {
        VitalThresholdRule temperature = new VitalThresholdRule(
                "TEST-TEMP", "1", VitalSign.TEMPERATURE, new BigDecimal("35.5"), new BigDecimal("41.0"),
                null, null, "Température anormale");

        assertThat(temperature.evaluate(withVital(ADULT, VitalSign.TEMPERATURE, "35.4"))).isPresent();
        assertThat(temperature.evaluate(withVital(ADULT, VitalSign.TEMPERATURE, "37.0"))).isEmpty();
        assertThat(temperature.evaluate(withVital(ADULT, VitalSign.TEMPERATURE, "41.2")))
                .map(DangerSignal::message)
                .contains("Température anormale — mesure : 41,2 °C");
    }

    @Test
    void appliesOnlyWithinItsAgeRangeWhenOneIsConfigured() {
        VitalThresholdRule childOnly = new VitalThresholdRule(
                "TEST-ENFANT", "1", VitalSign.RESPIRATORY_RATE, null, new BigDecimal("50"), 2, 12,
                "Fréquence respiratoire élevée");

        assertThat(childOnly.evaluate(withVital(1, VitalSign.RESPIRATORY_RATE, "60"))).isEmpty();
        assertThat(childOnly.evaluate(withVital(2, VitalSign.RESPIRATORY_RATE, "60"))).isPresent();
        assertThat(childOnly.evaluate(withVital(11, VitalSign.RESPIRATORY_RATE, "60"))).isPresent();
        assertThat(childOnly.evaluate(withVital(12, VitalSign.RESPIRATORY_RATE, "60"))).isEmpty();
    }

    @Test
    void rejectsARuleWithoutAnyThreshold() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new VitalThresholdRule(
                        "SANS-SEUIL", "1", VitalSign.SPO2, null, null, null, null, "message"))
                .withMessageContaining("SANS-SEUIL");
    }

    @Test
    void rejectsARuleWhoseLowerThresholdExceedsItsUpperThreshold() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new VitalThresholdRule(
                        "INVERSE", "1", VitalSign.SPO2, new BigDecimal("95"), new BigDecimal("90"), null, null,
                        "message"));
    }

    @Test
    void rejectsARuleWithoutIdentifierVersionOrMessage() {
        assertThatIllegalArgumentException().isThrownBy(() -> new VitalThresholdRule(
                " ", "1", VitalSign.SPO2, BigDecimal.ONE, null, null, null, "message"));
        assertThatIllegalArgumentException().isThrownBy(() -> new VitalThresholdRule(
                "ID", "", VitalSign.SPO2, BigDecimal.ONE, null, null, null, "message"));
        assertThatIllegalArgumentException().isThrownBy(() -> new VitalThresholdRule(
                "ID", "1", VitalSign.SPO2, BigDecimal.ONE, null, null, null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> new VitalThresholdRule(
                "ID", "1", null, BigDecimal.ONE, null, null, null, "message"));
    }

    private static ClinicalSnapshot withVital(int ageInMonths, VitalSign vital, String value) {
        return new ClinicalSnapshot(ageInMonths, Set.of(), Map.of(vital, new BigDecimal(value)));
    }
}
