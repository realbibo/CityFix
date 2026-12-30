package tn.esprit.cityfix.engagement.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Vue agrégée de l'engagement citoyen sur un signalement")
public record EngagementSummary(
        String reportId,
        long votes,
        @Schema(description = "L'appelant a-t-il déjà voté ?") boolean votedByMe,
        long comments,
        long feedbacks,
        @Schema(description = "null tant qu'il n'y a aucune note") Double averageRating,
        @Schema(description = "Votes nécessaires pour relever la priorité") int priorityThreshold,
        @Schema(description = "La priorité a-t-elle déjà été relevée ?") boolean priorityBoosted) {
}
