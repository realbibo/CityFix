package tn.esprit.cityfix.department.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Événement publié par le service Intervention sur l'exchange cityfix.events.
 * Statuts : PLANNED → ASSIGNED → IN_PROGRESS → DONE.
 * Les champs inconnus sont ignorés pour rester compatible si Intervention en ajoute.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record InterventionStatusChangedEvent(
        Long interventionId,
        String reportId,
        Long agentId,
        String departmentCode,
        String previousStatus,
        String newStatus) {
}
