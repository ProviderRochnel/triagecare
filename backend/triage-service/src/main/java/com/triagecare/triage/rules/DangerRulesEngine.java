package com.triagecare.triage.rules;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Moteur de règles de danger : déterministe, sans état, sans IA (RG-01, RG-02).
 * Il applique toutes les règles, dans l'ordre où elles sont déclarées, et renvoie chaque signe détecté.
 */
public final class DangerRulesEngine {

    private final List<DangerRule> rules;

    public DangerRulesEngine(List<DangerRule> rules) {
        Set<String> ids = new HashSet<>();
        for (DangerRule rule : rules) {
            if (!ids.add(rule.id())) {
                throw new IllegalArgumentException("Identifiant de règle en double : " + rule.id());
            }
        }
        this.rules = List.copyOf(rules);
    }

    public List<DangerSignal> evaluate(ClinicalSnapshot snapshot) {
        return rules.stream()
                .map(rule -> rule.evaluate(snapshot))
                .flatMap(Optional::stream)
                .toList();
    }

    public List<DangerRule> rules() {
        return rules;
    }
}
