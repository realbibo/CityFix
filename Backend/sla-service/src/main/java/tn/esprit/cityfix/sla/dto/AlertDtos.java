package tn.esprit.cityfix.sla.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import tn.esprit.cityfix.sla.entity.Alert;
import tn.esprit.cityfix.sla.entity.AlertChannel;
import tn.esprit.cityfix.sla.entity.AlertType;

import java.time.Instant;

public final class AlertDtos {

    private AlertDtos() {
    }

    @Schema(description = "Alerte de retard (cloche de l'application ou e-mail)")
    public record AlertResponse(
            @Schema(example = "1") Long id,
            @Schema(example = "department:ROADS") String recipientId,
            @Schema(example = "IN_APP") AlertChannel channel,
            @Schema(example = "SLA_BREACHED") AlertType type,
            String message,
            @Schema(example = "665f1c2ab4e8a73d1c9e0001") String reportId,
            boolean read,
            Instant createdAt) {

        public static AlertResponse of(Alert a) {
            return new AlertResponse(a.getId(), a.getRecipientId(), a.getChannel(), a.getType(), a.getMessage(),
                    a.getReportId(), a.isRead(), a.getCreatedAt());
        }
    }
}
