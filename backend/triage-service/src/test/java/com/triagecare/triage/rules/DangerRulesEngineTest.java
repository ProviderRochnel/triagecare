package com.triagecare.triage.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.triagecare.triage.symptom.SymptomCode;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DangerRulesEngineTest {

    private static final VitalThresholdRule SPO2_LOW = new VitalThresholdRule(
            "CONST-SPO2-BAS", "1", VitalSign.SPO2, new BigDecimal("90"), null, null, null,
            "Saturation en oxygène basse");

    private final DangerRulesEngine engine = new DangerRulesEngine(rules());

    @Test
    void raisesNoAlertWhenNoRuleMatches() {
        ClinicalSnapshot healthyChild = new ClinicalSnapshot(
                24, Set.of(SymptomCode.FEVER), Map.of(VitalSign.SPO2, new BigDecimal("98")));

        assertThat(engine.evaluate(healthyChild)).isEmpty();
    }

    @Test
    void returnsEveryMatchingAlertInTheOrderTheRulesAreDeclared() {
        ClinicalSnapshot child = new ClinicalSnapshot(
                24,
                Set.of(SymptomCode.LETHARGIC_OR_UNCONSCIOUS, SymptomCode.CONVULSIONS),
                Map.of(VitalSign.SPO2, new BigDecimal("85")));

        assertThat(engine.evaluate(child))
                .extracting(DangerSignal::ruleId)
                .containsExactly("PCIME-SG-03", "PCIME-SG-04", "CONST-SPO2-BAS");
    }

    @Test
    void isDeterministic() {
        ClinicalSnapshot child = new ClinicalSnapshot(
                24, Set.of(SymptomCode.VOMITS_EVERYTHING, SymptomCode.CONVULSIONS),
                Map.of(VitalSign.SPO2, new BigDecimal("80")));

        List<DangerSignal> first = engine.evaluate(child);

        for (int i = 0; i < 20; i++) {
            assertThat(engine.evaluate(child)).isEqualTo(first);
        }
    }

    @Test
    void exposesItsRulesAsAnUnmodifiableList() {
        assertThat(engine.rules()).hasSize(5);
        assertThat(engine.rules()).isUnmodifiable();
    }

    @Test
    void rejectsTwoRulesWithTheSameIdentifier() {
        List<DangerRule> duplicated = new ArrayList<>(rules());
        duplicated.add(SPO2_LOW);

        assertThatIllegalArgumentException()
                .isThrownBy(() -> new DangerRulesEngine(duplicated))
                .withMessageContaining("CONST-SPO2-BAS");
    }

    private static List<DangerRule> rules() {
        List<DangerRule> rules = new ArrayList<>(PcimeGeneralDangerSignRule.all());
        rules.add(SPO2_LOW);
        return rules;
    }
}
