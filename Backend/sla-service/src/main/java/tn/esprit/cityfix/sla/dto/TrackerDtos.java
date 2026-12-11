package tn.esprit.cityfix.sla.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import tn.esprit.cityfix.sla.entity.Priority;
import tn.esprit.cityfix.sla.entity.SlaStatus;
import tn.esprit.cityfix.sla.entity.SlaTracker;

import java.time.Duration;
import java.time.Instant;

public final class TrackerDtos {

    private TrackerDtos() {
    }

    /**
     * Démarrage manuel du suivi : mêmes données que l'événement ReportClassified.
     * Sert aux tests et à la démo quand RabbitMQ n'est pas lancé.
     */
    @Schema(description = "Démarrer le suivi SLA d'un signalement (équivalent de l'événement ReportClassified)")
    public record StartTrackingRequest(
            @Schema(example = "665f1c2ab4e8a73d1c9e0001") @NotBlank(message = "reportId est obligatoire") String reportId,
            @Schema(example = "ROADS") @NotBlank(message = "category est obligatoire")
            @Pattern(regexp = "ROADS|LIGHTING|WASTE|WATER|GREEN",
                    message = "category doit être ROADS, LIGHTING, WASTE, WATER ou GREEN") String category,
            @Schema(example = "CRITICAL") @NotNull(message = "priority est obligatoire") Priority priority,
            @Schema(description = "Optionnel : par défaut le code de la catégorie", example = "ROADS")
            String departmentCode) {
    }

    @Schema(description = "Suivi SLA d'un signalement")
    public record TrackerResponse(
            @Schema(example = "1") Long id,
            @Schema(example = "665f1c2ab4e8a73d1c9e0001") String reportId,
            @Schema(example = "ROADS") String category,
            @Schema(example = "CRITICAL") Priority priority,
            @Schema(example = "ROADS") String departmentCode,
            Instant startedAt,
            @Schema(description = "Moment où le signalement passe AT_RISK") Instant warningAt,
            Instant deadline,
            @Schema(example = "ON_TRACK") SlaStatus status,
            @Schema(example = "0") int escalationLevel,
            @Schema(description = "Escalade en attente : le département n'a pas pu être joint") boolean escalationPending,
            @Schema(example = "IN_PROGRESS") String lastInterventionStatus,
            Instant resolvedAt,
            @Schema(description = "Minutes restantes avant l'échéance (négatif = retard)", example = "185")
            long remainingMinutes) {

        public static TrackerResponse of(SlaTracker t, Instant now) {
            Instant end = t.getResolvedAt() != null ? t.getResolvedAt() : now;
            return new TrackerResponse(t.getId(), t.getReportId(), t.getCategory(), t.getPriority(),
                    t.getDepartmentCode(), t.getStartedAt(), t.getWarningAt(), t.getDeadline(), t.getStatus(),
                    t.getEscalationLevel(), t.isEscalationPending(), t.getLastInterventionStatus(),
                    t.getResolvedAt(), Duration.between(end, t.getDeadline()).toMinutes());
        }
    }

    @Schema(description = "Résultat d'un contrôle des échéances")
    public record CheckReport(
            @Schema(description = "Passés AT_RISK", example = "1") int atRisk,
            @Schema(description = "Passés BREACHED (escalade niveau 1)", example = "1") int breached,
            @Schema(description = "Escalades en attente relancées avec succès", example = "0") int retried,
            @Schema(description = "Escalades niveau 2 (administrateur)", example = "0") int escalatedToAdmin) {
    }
}
