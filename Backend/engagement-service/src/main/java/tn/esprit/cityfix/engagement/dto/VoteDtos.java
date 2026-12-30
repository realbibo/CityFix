package tn.esprit.cityfix.engagement.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import tn.esprit.cityfix.engagement.entity.Vote;

import java.time.Instant;

public final class VoteDtos {

    private VoteDtos() {
    }

    @Schema(name = "VoteRequest")
    public record Request(
            @Schema(description = "Identifiant du signalement", example = "6745f1c2a9b3e84d1c0f7a21")
            @NotBlank(message = "reportId est obligatoire") String reportId) {
    }

    @Schema(name = "VoteResponse")
    public record Response(Long id, String reportId, String citizenId, Instant createdAt) {

        public static Response from(Vote v) {
            return new Response(v.getId(), v.getReportId(), v.getCitizenId(), v.getCreatedAt());
        }
    }
}
