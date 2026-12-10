package tn.esprit.cityfix.report.messaging;

import java.time.Instant;
import java.util.List;

/**
 * Contrats des événements RabbitMQ (exchange topic cityfix.events), sérialisés en JSON.
 * Les champs inconnus sont ignorés : un producteur peut en ajouter sans casser ce service.
 */
public final class Events {

    private Events() {
    }

    public static final String REPORT_CREATED = "report.created";
    public static final String REPORT_CLASSIFIED = "report.classified";
    public static final String INTERVENTION_STATUS_CHANGED = "intervention.status-changed";
    public static final String PRIORITY_BOOSTED = "engagement.priority-boosted";
    public static final String SLA_BREACHED = "sla.breached";

    /** Publié par report-service → ai-classification-service. */
    public record ReportCreated(String reportId, String title, String description, String category,
                                List<String> photos, Double latitude, Double longitude, String citizenId,
                                Instant createdAt) {
    }

    /** Publié par ai-classification-service. */
    public record ReportClassified(String reportId, String category, String priority, String departmentCode,
                                   Double confidence) {
    }

    /** Publié par intervention-service (status : PLANNED, ASSIGNED, IN_PROGRESS, DONE). */
    public record InterventionStatusChanged(String interventionId, String reportId, String agentId, String status) {
    }

    /** Publié par engagement-service à 10 votes. */
    public record PriorityBoosted(String reportId, Integer votes) {
    }

    /** Publié par sla-service quand le délai est dépassé. */
    public record SlaBreached(String reportId, String departmentCode, Integer escalationLevel) {
    }
}
