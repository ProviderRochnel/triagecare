package com.triagecare.triage.consultation;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;

/**
 * Alerte « Référer en urgence » produite par une règle de danger (F-05). Elle enregistre
 * l'identifiant et la version de la règle (RG-02) et n'est jamais créée ni supprimée par l'IA.
 */
@Embeddable
public record DangerAlert(
        @Column(name = "rule_id", nullable = false, length = 50) String ruleId,
        @Column(name = "rule_version", nullable = false, length = 20) String ruleVersion,
        @Column(name = "message", nullable = false, length = 500) String message,
        @Column(name = "created_at", nullable = false) Instant createdAt) {}
