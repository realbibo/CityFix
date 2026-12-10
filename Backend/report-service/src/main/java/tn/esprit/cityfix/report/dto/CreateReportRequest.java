package tn.esprit.cityfix.report.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.esprit.cityfix.report.domain.Category;

import java.util.List;

@Schema(description = "Nouveau signalement envoyé par un citoyen")
public record CreateReportRequest(
        @NotBlank @Size(max = 120)
        @Schema(example = "Nid-de-poule dangereux")
        String title,

        @NotBlank @Size(max = 2000)
        @Schema(example = "Un grand trou au milieu de la chaussée devant l'école, deux voitures ont déjà crevé.")
        String description,

        @Schema(description = "Optionnelle : l'IA la détecte si elle est absente", example = "ROADS")
        Category category,

        @Size(max = 5)
        @Schema(description = "URLs des photos (5 max)", example = "[\"https://cdn.cityfix.tn/photos/r1.jpg\"]")
        List<@NotBlank String> photos,

        @NotNull @DecimalMin("-90") @DecimalMax("90")
        @Schema(example = "36.8065")
        Double latitude,

        @NotNull @DecimalMin("-180") @DecimalMax("180")
        @Schema(example = "10.1815")
        Double longitude,

        @Size(max = 200)
        @Schema(example = "Avenue Habib Bourguiba, Tunis")
        String address
) {
}
