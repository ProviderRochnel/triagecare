package com.triagecare.triage.rules;

import static org.assertj.core.api.Assertions.assertThat;

import com.triagecare.triage.symptom.SymptomCode;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Signes généraux de danger de la PCIME (OMS) chez l'enfant de 2 mois à 5 ans (RG-03).
 */
class PcimeGeneralDangerSignRuleTest {

    private static final int TWO_YEARS = 24;

    private final List<DangerRule> rules = PcimeGeneralDangerSignRule.all();

    @Test
    void definesTheFourGeneralDangerSignsWithStableIdsAndVersions() {
        assertThat(rules)
                .extracting(DangerRule::id)
                .containsExactly("PCIME-SG-01", "PCIME-SG-02", "PCIME-SG-03", "PCIME-SG-04");
        assertThat(rules).allSatisfy(rule -> assertThat(rule.version()).isEqualTo("1"));
    }

    @ParameterizedTest
    @EnumSource(
            value = SymptomCode.class,
            names = {"UNABLE_TO_DRINK_OR_BREASTFEED", "VOMITS_EVERYTHING", "CONVULSIONS", "LETHARGIC_OR_UNCONSCIOUS"})
    void eachGeneralDangerSignRaisesExactlyOneAlertForAChild(SymptomCode sign) {
        ClinicalSnapshot child = snapshot(TWO_YEARS, sign);

        List<DangerSignal> signals = evaluateAll(child);

        assertThat(signals).hasSize(1);
        assertThat(signals.getFirst().message()).startsWith("Signe général de danger (PCIME)");
    }

    @Test
    void alertCarriesRuleIdentityAndReadableMessage() {
        List<DangerSignal> signals = evaluateAll(snapshot(TWO_YEARS, SymptomCode.CONVULSIONS));

        assertThat(signals).containsExactly(
                new DangerSignal("PCIME-SG-03", "1", "Signe général de danger (PCIME) : convulsions"));
    }

    @ParameterizedTest(name = "{0} mois")
    @ValueSource(ints = {2, 3, 12, 59})
    void appliesFromTwoMonthsUpToFiveYearsExcluded(int ageInMonths) {
        assertThat(evaluateAll(snapshot(ageInMonths, SymptomCode.VOMITS_EVERYTHING))).hasSize(1);
    }

    @ParameterizedTest(name = "{0} mois")
    @ValueSource(ints = {0, 1, 60, 61, 240})
    void doesNotApplyOutsideTheTwoMonthsToFiveYearsRange(int ageInMonths) {
        assertThat(evaluateAll(snapshot(ageInMonths, SymptomCode.VOMITS_EVERYTHING))).isEmpty();
    }

    @Test
    void ignoresSymptomsThatAreNotGeneralDangerSigns() {
        assertThat(evaluateAll(snapshot(TWO_YEARS, SymptomCode.FEVER, SymptomCode.COUGH))).isEmpty();
    }

    private List<DangerSignal> evaluateAll(ClinicalSnapshot snapshot) {
        return rules.stream().flatMap(rule -> rule.evaluate(snapshot).stream()).toList();
    }

    private static ClinicalSnapshot snapshot(int ageInMonths, SymptomCode... symptoms) {
        return new ClinicalSnapshot(ageInMonths, Set.of(symptoms), Map.of());
    }
}
