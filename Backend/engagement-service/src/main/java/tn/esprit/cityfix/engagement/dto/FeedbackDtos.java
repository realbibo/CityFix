package tn.esprit.cityfix.engagement.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.cityfix.engagement.entity.Feedback;
import tn.esprit.cityfix.engagement.repository.FeedbackRepository;

import java.time.Instant;

public final class FeedbackDtos {

    private FeedbackDtos() {
    }

    @Schema(name = "FeedbackRequest")
    public record Request(
            @Schema(example = "6745f1c2a9b3e84d1c0f7a21")
            @NotBlank(message = "reportId est obligatoire") String reportId,
            @Schema(description = "Note de 1 à 5", example = "4")
            @NotNull(message = "La note est obligatoire")
            @Min(value = 1, message = "Note entre 1 et 5") @Max(value = 5, message = "Note entre 1 et 5") Integer rating,
            @Schema(example = "Réparé en deux jours, merci.")
            @Size(max = 2000, message = "2000 caractères maximum") String comment) {
    }

    @Schema(name = "FeedbackUpdate")
    public record Update(
            @Schema(description = "Note de 1 à 5", example = "5")
            @NotNull(message = "La note est obligatoire")
            @Min(value = 1, message = "Note entre 1 et 5") @Max(value = 5, message = "Note entre 1 et 5") Integer rating,
            @Size(max = 2000, message = "2000 caractères maximum") String comment) {
    }

    @Schema(name = "FeedbackResponse")
    public record Response(Long id, String reportId, String interventionId, String citizenId, String departmentCode,
                           int rating, String comment, Instant createdAt, Instant updatedAt) {

        public static Response from(Feedback f) {
            return new Response(f.getId(), f.getReportId(), f.getInterventionId(), f.getCitizenId(),
                    f.getDepartmentCode(), f.getRating(), f.getComment(), f.getCreatedAt(), f.getUpdatedAt());
        }
    }

    @Schema(name = "FeedbackStats", description = "average est null tant qu'il n'y a aucune note")
    public record Stats(String departmentCode, long count, Double average) {

        public static Stats of(String departmentCode, FeedbackRepository.Stats s) {
            return new Stats(departmentCode, s.getCount(), s.getAverage());
        }
    }
}
