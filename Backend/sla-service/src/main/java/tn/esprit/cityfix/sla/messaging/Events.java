package tn.esprit.cityfix.sla.messaging;

import java.time.Instant;

/**
 * Contrats des événements RabbitMQ (exchange topic cityfix.events), sérialisés en JSON.
 * Mêmes noms et champs que report-service (Events.java) ; les champs inconnus sont ignorés,
 * un producteur peut donc en ajouter sans casser ce service.
 */
public final class Events {

    private Events() {
    }

    public static final String REPORT_CLASSIFIED = "report.classified";
    public static final String INTERVENTION_STATUS_CHANGED = "intervention.status-changed";
    public static final String INTERVENTION_COMPLETED = "intervention.completed";
    public static final String SLA_BREACHED = "sla.breached";

    /** Publié par ai-classification-service : démarre le suivi SLA. */
    public record ReportClassified(String reportId, String category, String priority, String departmentCode,
                                   Double confidence) {
    }

    /** Publié par intervention-service (status : PLANNED, ASSIGNED, IN_PROGRESS, DONE). */
    public record InterventionStatusChanged(String interventionId, String reportId, String agentId, String status) {
    }

    /** Publié par intervention-service à la fin des travaux : clôture le suivi (MET ou BREACHED). */
    public record InterventionCompleted(String interventionId, String reportId, String agentId, Instant completedAt) {
    }

    /** Publié par sla-service quand l'échéance est dépassée (niveau 1) et à chaque escalade suivante. */
    public record SlaBreached(String reportId, String departmentCode, Integer escalationLevel) {
    }
}
