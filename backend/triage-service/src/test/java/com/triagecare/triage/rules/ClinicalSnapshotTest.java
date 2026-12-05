package com.triagecare.triage.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.triagecare.triage.symptom.SymptomCode;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ClinicalSnapshotTest {

    @Test
    void rejectsANegativeAge() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new ClinicalSnapshot(-1, Set.of(), Map.of()));
    }

    @Test
    void isImmutableEvenIfTheSourceCollectionsChange() {
        Set<SymptomCode> symptoms = new HashSet<>(Set.of(SymptomCode.FEVER));
        Map<VitalSign, BigDecimal> vitals = new HashMap<>(Map.of(VitalSign.SPO2, new BigDecimal("97")));

        ClinicalSnapshot snapshot = new ClinicalSnapshot(24, symptoms, vitals);
        symptoms.add(SymptomCode.CONVULSIONS);
        vitals.put(VitalSign.SPO2, new BigDecimal("70"));

        assertThat(snapshot.hasSymptom(SymptomCode.CONVULSIONS)).isFalse();
        assertThat(snapshot.vital(VitalSign.SPO2)).contains(new BigDecimal("97"));
        assertThat(snapshot.vital(VitalSign.TEMPERATURE)).isEmpty();
    }
}
