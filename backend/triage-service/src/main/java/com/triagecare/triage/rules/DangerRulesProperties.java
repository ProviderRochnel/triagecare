package com.triagecare.triage.rules;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Seuils de constantes paramétrés par le médecin référent (RG-03), sous
 * {@code triagecare.danger-rules.vital-thresholds}. Chaque seuil est validé au démarrage :
 * une règle mal décrite empêche le service de démarrer plutôt que d'être ignorée.
 */
@ConfigurationProperties("triagecare.danger-rules")
public record DangerRulesProperties(@DefaultValue List<VitalThresholdRule> vitalThresholds) {

    public DangerRulesProperties {
        vitalThresholds = List.copyOf(vitalThresholds);
    }
}
