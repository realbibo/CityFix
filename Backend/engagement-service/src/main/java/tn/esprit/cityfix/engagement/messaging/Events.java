package tn.esprit.cityfix.engagement.messaging;

/** Contrats des événements RabbitMQ (exchange topic cityfix.events), en JSON. */
public final class Events {

    private Events() {
    }

    public static final String INTERVENTION_COMPLETED = "intervention.completed";
    public static final String PRIORITY_BOOSTED = "engagement.priority-boosted";

    /** Publié par intervention-service. */
    public record InterventionCompleted(String interventionId, String reportId) {
    }

    /** Publié par ce service, consommé par report-service qui relève la priorité. */
    public record PriorityBoosted(String reportId, long votes) {
    }
}
