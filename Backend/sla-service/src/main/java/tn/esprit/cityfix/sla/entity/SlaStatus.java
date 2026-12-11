package tn.esprit.cityfix.sla.entity;

/**
 * Cycle de vie d'un SlaTracker :
 * ON_TRACK → AT_RISK (seuil d'alerte dépassé) → BREACHED (échéance dépassée),
 * ou MET quand l'intervention est terminée avant l'échéance.
 */
public enum SlaStatus {
    ON_TRACK, AT_RISK, BREACHED, MET
}
