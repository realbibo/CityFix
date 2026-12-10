package tn.esprit.cityfix.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.cityfix.report.domain.ReportStatus;

public record UpdateStatusRequest(
        @NotNull @Schema(example = "IN_PROGRESS") ReportStatus status,
        @Size(max = 500) @Schema(example = "Équipe voirie envoyée sur place") String comment
) {
}
