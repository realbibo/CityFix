package tn.esprit.cityfix.sla.entity;

public enum AlertType {
    /** Seuil d'alerte dépassé : l'échéance approche. */
    SLA_AT_RISK,
    /** Échéance dépassée : escalade au responsable du département (niveau 1). */
    SLA_BREACHED,
    /** Toujours en retard, ou escalade manuelle : escalade à l'administrateur (niveau 2 et plus). */
    SLA_ESCALATED,
    /** Le département n'a pas pu être joint : l'escalade est en attente et sera relancée. */
    ESCALATION_PENDING
}
