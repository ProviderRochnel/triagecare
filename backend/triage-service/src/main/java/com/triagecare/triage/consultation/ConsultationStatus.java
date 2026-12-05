package com.triagecare.triage.consultation;

import java.util.EnumSet;
import java.util.Set;

/**
 * Cycle de vie d'une consultation (RG-07) :
 * BROUILLON → EN_ATTENTE_VALIDATION → VALIDEE → REVUE,
 * ou EN_ATTENTE_VALIDATION → REFEREE_URGENCE → REVUE.
 */
public enum ConsultationStatus {
    BROUILLON,
    EN_ATTENTE_VALIDATION,
    VALIDEE,
    REFEREE_URGENCE,
    REVUE;

    public boolean canTransitionTo(ConsultationStatus target) {
        return nextStatuses().contains(target);
    }

    /** Une consultation est close dès qu'elle a été validée ou référée par le soignant (CA-05). */
    public boolean isClosed() {
        return this == VALIDEE || this == REFEREE_URGENCE || this == REVUE;
    }

    private Set<ConsultationStatus> nextStatuses() {
        return switch (this) {
            case BROUILLON -> EnumSet.of(EN_ATTENTE_VALIDATION);
            case EN_ATTENTE_VALIDATION -> EnumSet.of(VALIDEE, REFEREE_URGENCE);
            case VALIDEE, REFEREE_URGENCE -> EnumSet.of(REVUE);
            case REVUE -> EnumSet.noneOf(ConsultationStatus.class);
        };
    }
}
