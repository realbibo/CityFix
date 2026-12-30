package tn.esprit.cityfix.sla.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import tn.esprit.cityfix.sla.entity.Priority;
import tn.esprit.cityfix.sla.entity.SlaPolicy;

public final class PolicyDtos {

    private PolicyDtos() {
    }

    @Schema(description = "Politique SLA : délai maximal pour une catégorie et une priorité")
    public record PolicyResponse(
            @Schema(example = "1") Long id,
            @Schema(example = "ROADS") String category,
            @Schema(example = "CRITICAL") Priority priority,
            @Schema(description = "Délai maximal (heures ; minutes avec le profil demo)", example = "4") int maxDelayHours,
            @Schema(description = "Part du délai au-delà de laquelle le signalement passe AT_RISK", example = "0.75")
            double warningThreshold) {

        public static PolicyResponse of(SlaPolicy p) {
            return new PolicyResponse(p.getId(), p.getCategory(), p.getPriority(), p.getMaxDelayHours(),
                    p.getWarningThreshold());
        }
    }

    @Schema(description = "Modification du délai d'une politique (catégorie dans l'URI, priorité dans le corps)")
    public record UpdatePolicyRequest(
            @Schema(example = "CRITICAL") @NotNull(message = "priority est obligatoire") Priority priority,
            @Schema(example = "6") @NotNull(message = "maxDelayHours est obligatoire")
            @Min(value = 1, message = "maxDelayHours doit être au moins 1")
            @Max(value = 720, message = "maxDelayHours doit être au plus 720 (30 jours)") Integer maxDelayHours,
            @Schema(description = "Optionnel : seuil d'alerte entre 0.1 et 0.95", example = "0.75")
            @DecimalMin(value = "0.1", message = "warningThreshold doit être au moins 0.1")
            @DecimalMax(value = "0.95", message = "warningThreshold doit être au plus 0.95") Double warningThreshold) {
    }
}
