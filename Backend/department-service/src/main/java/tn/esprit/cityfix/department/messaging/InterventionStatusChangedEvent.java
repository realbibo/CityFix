package tn.esprit.cityfix.department.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Événement publié par intervention-service (clé intervention.status-changed sur cityfix.events).
 * Même contrat que report-service : status = PLANNED, ASSIGNED, IN_PROGRESS ou DONE.
 * agentId est l'id de l'agent dans ce service (ou son keycloakId). Les champs inconnus sont ignorés.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record InterventionStatusChangedEvent(
        String interventionId,
        String reportId,
        String agentId,
        String status) {
}
