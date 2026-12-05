package com.triagecare.triage.rules;

import java.util.Optional;

/**
 * Règle de danger déterministe et versionnée (RG-02).
 * Toute modification de la logique ou des seuils d'une règle impose d'incrémenter sa version,
 * car chaque alerte enregistre l'identifiant et la version de la règle qui l'a produite.
 */
public interface DangerRule {

    String id();

    String version();

    Optional<DangerSignal> evaluate(ClinicalSnapshot snapshot);
}
