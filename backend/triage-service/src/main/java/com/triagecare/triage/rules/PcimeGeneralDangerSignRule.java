package com.triagecare.triage.rules;

import com.triagecare.triage.symptom.SymptomCode;
import java.util.List;
import java.util.Optional;

/**
 * Signes généraux de danger de la PCIME (Prise en charge intégrée des maladies de l'enfant, OMS)
 * pour l'enfant de 2 mois à 5 ans (RG-03) : la présence d'un seul de ces signes impose de référer
 * en urgence. Règles initiales à faire valider par le médecin référent.
 */
public final class PcimeGeneralDangerSignRule implements DangerRule {

    static final int MIN_AGE_MONTHS = 2;
    static final int MAX_AGE_MONTHS_EXCLUSIVE = 60;

    private static final String VERSION = "1";
    private static final String MESSAGE_PREFIX = "Signe général de danger (PCIME) : ";

    private final String id;
    private final SymptomCode sign;
    private final String message;

    private PcimeGeneralDangerSignRule(String id, SymptomCode sign, String description) {
        this.id = id;
        this.sign = sign;
        this.message = MESSAGE_PREFIX + description;
    }

    /** Les quatre signes généraux de danger, dans un ordre stable. */
    public static List<DangerRule> all() {
        return List.of(
                new PcimeGeneralDangerSignRule(
                        "PCIME-SG-01", SymptomCode.UNABLE_TO_DRINK_OR_BREASTFEED, "incapable de boire ou de téter"),
                new PcimeGeneralDangerSignRule("PCIME-SG-02", SymptomCode.VOMITS_EVERYTHING, "vomit tout"),
                new PcimeGeneralDangerSignRule("PCIME-SG-03", SymptomCode.CONVULSIONS, "convulsions"),
                new PcimeGeneralDangerSignRule(
                        "PCIME-SG-04", SymptomCode.LETHARGIC_OR_UNCONSCIOUS, "léthargie ou inconscience"));
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String version() {
        return VERSION;
    }

    @Override
    public Optional<DangerSignal> evaluate(ClinicalSnapshot snapshot) {
        boolean childInScope = snapshot.ageInMonths() >= MIN_AGE_MONTHS
                && snapshot.ageInMonths() < MAX_AGE_MONTHS_EXCLUSIVE;
        if (childInScope && snapshot.hasSymptom(sign)) {
            return Optional.of(new DangerSignal(id, VERSION, message));
        }
        return Optional.empty();
    }
}
