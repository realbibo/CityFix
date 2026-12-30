package tn.esprit.cityfix.engagement.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import tn.esprit.cityfix.engagement.entity.Comment;

import java.time.Instant;

public final class CommentDtos {

    private CommentDtos() {
    }

    @Schema(name = "CommentRequest")
    public record Request(
            @Schema(example = "6745f1c2a9b3e84d1c0f7a21")
            @NotBlank(message = "reportId est obligatoire") String reportId,
            @Schema(example = "Le trou s'est agrandi depuis hier.")
            @NotBlank(message = "Le commentaire est vide")
            @Size(max = 2000, message = "2000 caractères maximum") String content) {
    }

    @Schema(name = "CommentUpdate")
    public record Update(
            @Schema(example = "Le trou fait maintenant 50 cm.")
            @NotBlank(message = "Le commentaire est vide")
            @Size(max = 2000, message = "2000 caractères maximum") String content) {
    }

    @Schema(name = "CommentResponse")
    public record Response(Long id, String reportId, String citizenId, String authorName, String content,
                           Instant createdAt, Instant updatedAt) {

        public static Response from(Comment c) {
            return new Response(c.getId(), c.getReportId(), c.getCitizenId(), c.getAuthorName(), c.getContent(),
                    c.getCreatedAt(), c.getUpdatedAt());
        }
    }
}
