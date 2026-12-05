package com.triagecare.triage.symptom;

/**
 * Catalogue des symptômes structurés (F-04). Le code est stocké en base : ne jamais renommer
 * une constante existante, en ajouter une nouvelle si besoin.
 */
public enum SymptomCode {
    // Signes généraux de danger de la PCIME (OMS), utilisés par les règles de danger.
    UNABLE_TO_DRINK_OR_BREASTFEED("Incapable de boire ou de téter", SymptomCategory.DANGER_SIGN),
    VOMITS_EVERYTHING("Vomit tout", SymptomCategory.DANGER_SIGN),
    CONVULSIONS("Convulsions", SymptomCategory.DANGER_SIGN),
    LETHARGIC_OR_UNCONSCIOUS("Léthargique ou inconscient", SymptomCategory.DANGER_SIGN),

    FEVER("Fièvre", SymptomCategory.GENERAL),
    FATIGUE("Fatigue inhabituelle", SymptomCategory.GENERAL),
    LOSS_OF_APPETITE("Perte d’appétit", SymptomCategory.GENERAL),

    COUGH("Toux", SymptomCategory.RESPIRATORY),
    DIFFICULT_BREATHING("Difficultés respiratoires", SymptomCategory.RESPIRATORY),
    CHEST_INDRAWING("Tirage sous-costal", SymptomCategory.RESPIRATORY),
    CHEST_PAIN("Douleur thoracique", SymptomCategory.RESPIRATORY),

    DIARRHOEA("Diarrhée", SymptomCategory.DIGESTIVE),
    BLOOD_IN_STOOL("Sang dans les selles", SymptomCategory.DIGESTIVE),
    VOMITING("Vomissements", SymptomCategory.DIGESTIVE),
    ABDOMINAL_PAIN("Douleurs abdominales", SymptomCategory.DIGESTIVE),

    HEADACHE("Céphalées", SymptomCategory.NEUROLOGICAL),
    STIFF_NECK("Raideur de la nuque", SymptomCategory.NEUROLOGICAL),

    SORE_THROAT("Mal de gorge", SymptomCategory.EAR_THROAT),
    RUNNY_NOSE("Écoulement nasal", SymptomCategory.EAR_THROAT),
    EAR_PAIN("Douleur d’oreille", SymptomCategory.EAR_THROAT),
    EAR_DISCHARGE("Écoulement de l’oreille", SymptomCategory.EAR_THROAT),

    RASH("Éruption cutanée", SymptomCategory.SKIN),
    ITCHING("Démangeaisons", SymptomCategory.SKIN),

    PAINFUL_URINATION("Brûlures mictionnelles", SymptomCategory.URINARY),

    OTHER("Autre symptôme (à préciser)", SymptomCategory.OTHER);

    private final String label;
    private final SymptomCategory category;

    SymptomCode(String label, SymptomCategory category) {
        this.label = label;
        this.category = category;
    }

    public String label() {
        return label;
    }

    public SymptomCategory category() {
        return category;
    }
}
