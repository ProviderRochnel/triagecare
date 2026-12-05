package com.triagecare.triage.rules;

/** Signe de danger détecté par une règle : il devient une alerte « Référer en urgence ». */
public record DangerSignal(String ruleId, String ruleVersion, String message) {}
