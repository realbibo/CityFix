package tn.esprit.cityfix.department.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.cityfix.department.entity.Agent;
import tn.esprit.cityfix.department.entity.DepartmentCode;

/** Corps de requête et de réponse pour les agents. */
public final class AgentDtos {

    private AgentDtos() {
    }

    public record CreateAgentRequest(
            @Schema(example = "3f2b9c1e-8a7d-4e21-9b0f-1c2d3e4f5a6b") @NotBlank @Size(max = 64) String keycloakId,
            @Schema(example = "Sami Ben Ali") @NotBlank @Size(max = 120) String fullName,
            @Schema(example = "ROADS") @NotBlank String departmentCode,
            @Schema(description = "Zone du même département (facultatif)", example = "1") Long zoneId) {
    }

    public record AvailabilityRequest(@Schema(example = "false") @NotNull Boolean available) {
    }

    public record AgentResponse(Long id, String keycloakId, String fullName,
                                Long departmentId, DepartmentCode departmentCode,
                                Long zoneId, String zoneName,
                                boolean available, int activeJobs) {

        public static AgentResponse from(Agent a) {
            var zone = a.getZone();
            return new AgentResponse(a.getId(), a.getKeycloakId(), a.getFullName(),
                    a.getDepartment().getId(), a.getDepartment().getCode(),
                    zone == null ? null : zone.getId(), zone == null ? null : zone.getName(),
                    a.isAvailable(), a.getActiveJobs());
        }
    }
}
