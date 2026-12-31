package com.triagecare.ai.suggestion;

import com.triagecare.ai.protocol.RetrievedPassage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Prompts de suggestion. Le prompt système est versionné (RG-06) : toute modification passe par
 * un nouveau fichier {@code suggestion-system-vN.txt} et la mise à jour de {@link #VERSION}.
 * Le résumé de consultation ne contient que des données cliniques non identifiantes (RG-08).
 */
@Component
public class SuggestionPrompts {

    public static final String VERSION = "suggestion-v1";
    static final int MAX_SYMPTOM_QUERIES = 8;
    private static final String SYSTEM_PROMPT = "prompts/suggestion-system-v1.txt";

    private final String system;

    SuggestionPrompts() {
        try {
            this.system = new ClassPathResource(SYSTEM_PROMPT).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Prompt système introuvable : " + SYSTEM_PROMPT, e);
        }
    }

    public String system() {
        return system;
    }

    /** Texte de recherche des passages : le résumé clinique, sans les consignes. */
    /**
     * Requêtes de recherche des passages : le résumé complet, puis une requête par symptôme (au plus
     * {@value #MAX_SYMPTOM_QUERIES}) pour que chaque plainte trouve son protocole.
     */
    public List<String> retrievalQueries(SuggestionRequest request) {
        List<String> queries = new ArrayList<>();
        queries.add(summary(request));
        String patient = "Patient de " + age(request.ageInMonths()) + " : ";
        request.symptoms().stream()
                .limit(MAX_SYMPTOM_QUERIES)
                .map(symptom -> patient + symptom(symptom))
                .forEach(queries::add);
        return queries;
    }

    public String user(SuggestionRequest request, List<RetrievedPassage> passages) {
        StringBuilder prompt = new StringBuilder("Consultation (données non identifiantes) :\n")
                .append(summary(request))
                .append("\nPassages de protocoles :\n");
        for (int i = 0; i < passages.size(); i++) {
            RetrievedPassage passage = passages.get(i);
            prompt.append("\n[P").append(i + 1).append("] Document : « ").append(passage.document())
                    .append(" » — Section : « ").append(passage.section()).append(" »\n")
                    .append(passage.content()).append('\n');
        }
        return prompt.toString();
    }

    private static String summary(SuggestionRequest request) {
        List<String> lines = new ArrayList<>();
        lines.add("- Âge : " + age(request.ageInMonths()) + " ; sexe : "
                + (request.sex() == SuggestionRequest.Sex.FEMALE ? "féminin" : "masculin")
                + (Boolean.TRUE.equals(request.pregnant()) ? " ; enceinte" : ""));
        if (request.onsetDays() != null) {
            lines.add("- Évolution : depuis " + request.onsetDays() + " jour" + (request.onsetDays() > 1 ? "s" : ""));
        }
        lines.add("- Constantes : " + vitals(request.vitals()));
        lines.add("- Symptômes : " + symptoms(request.symptoms()));
        lines.add("- Alertes de danger levées par les règles : " + alerts(request.dangerAlerts()));
        return String.join("\n", lines) + "\n";
    }

    private static String age(int months) {
        if (months < 24) {
            return months + " mois";
        }
        int years = months / 12;
        int remainder = months % 12;
        return years + " ans" + (remainder > 0 ? " et " + remainder + " mois" : "") + " (" + months + " mois)";
    }

    private static String vitals(SuggestionRequest.Vitals vitals) {
        if (vitals == null) {
            return "non mesurées";
        }
        StringJoiner joiner = new StringJoiner(" ; ").setEmptyValue("non mesurées");
        add(joiner, "température", vitals.temperatureC(), "°C");
        add(joiner, "fréquence cardiaque", vitals.heartRate(), "/min");
        add(joiner, "fréquence respiratoire", vitals.respiratoryRate(), "/min");
        add(joiner, "SpO2", vitals.spo2(), "%");
        if (vitals.systolicBp() != null && vitals.diastolicBp() != null) {
            joiner.add("pression artérielle " + vitals.systolicBp() + "/" + vitals.diastolicBp() + " mmHg");
        } else {
            add(joiner, "pression artérielle systolique", vitals.systolicBp(), "mmHg");
            add(joiner, "pression artérielle diastolique", vitals.diastolicBp(), "mmHg");
        }
        add(joiner, "glycémie", vitals.glucoseGPerL(), "g/L");
        return joiner.toString();
    }

    private static void add(StringJoiner joiner, String name, Number value, String unit) {
        if (value != null) {
            String number = value instanceof BigDecimal decimal
                    ? decimal.stripTrailingZeros().toPlainString().replace('.', ',')
                    : value.toString();
            joiner.add(name + " " + number + " " + unit);
        }
    }

    private static String symptoms(List<SuggestionRequest.Symptom> symptoms) {
        StringJoiner joiner = new StringJoiner(" ; ").setEmptyValue("aucun symptôme saisi");
        for (SuggestionRequest.Symptom symptom : symptoms) {
            joiner.add(symptom(symptom));
        }
        return joiner.toString();
    }

    private static String symptom(SuggestionRequest.Symptom symptom) {
        return symptom.label() + (symptom.severity() == null ? "" : " (" + severity(symptom.severity()) + ")");
    }

    private static String severity(SuggestionRequest.Severity severity) {
        return switch (severity) {
            case MILD -> "intensité légère";
            case MODERATE -> "intensité modérée";
            case SEVERE -> "intensité sévère";
        };
    }

    private static String alerts(List<SuggestionRequest.DangerAlert> alerts) {
        StringJoiner joiner = new StringJoiner(" ; ").setEmptyValue("aucune");
        for (SuggestionRequest.DangerAlert alert : alerts) {
            joiner.add(alert.message() + " [" + alert.ruleId() + "]");
        }
        return joiner.toString();
    }
}
