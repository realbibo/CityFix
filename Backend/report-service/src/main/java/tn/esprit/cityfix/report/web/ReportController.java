package tn.esprit.cityfix.report.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.cityfix.report.domain.Category;
import tn.esprit.cityfix.report.domain.ReportStatus;
import tn.esprit.cityfix.report.dto.CreateReportRequest;
import tn.esprit.cityfix.report.dto.ReportResponse;
import tn.esprit.cityfix.report.dto.UpdateStatusRequest;
import tn.esprit.cityfix.report.exception.UnauthorizedException;
import tn.esprit.cityfix.report.service.ReportService;

import java.util.Arrays;
import java.util.List;

/**
 * Identité de l'appelant : en-têtes X-User-Id et X-User-Roles.
 * Ils seront remplis par l'API Gateway à partir du JWT Keycloak (séance 8) ;
 * en attendant, on peut les saisir dans Swagger.
 */
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@Validated
@Tag(name = "Signalements", description = "Création, consultation et cycle de vie des signalements")
public class ReportController {

    static final String USER_HEADER = "X-User-Id";
    static final String ROLES_HEADER = "X-User-Roles";

    private final ReportService reports;

    @Operation(summary = "Créer un signalement", description = "Publie ReportCreated sur RabbitMQ pour la classification IA.")
    @ApiResponse(responseCode = "201", description = "Signalement créé")
    @ApiResponse(responseCode = "400", description = "Données invalides")
    @PostMapping
    public ResponseEntity<ReportResponse> create(@Valid @RequestBody CreateReportRequest request,
                                                 @RequestHeader(value = USER_HEADER, required = false) String userId) {
        var created = reports.create(request, userId == null || userId.isBlank() ? "anonymous" : userId);
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}")
                .buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(ReportResponse.from(created));
    }

    @Operation(summary = "Détail d'un signalement", description = "Appelé par Intervention et Engagement (OpenFeign).")
    @ApiResponse(responseCode = "200", description = "Trouvé")
    @ApiResponse(responseCode = "404", description = "Introuvable")
    @GetMapping("/{id}")
    public ReportResponse get(@PathVariable String id) {
        return ReportResponse.from(reports.get(id));
    }

    @Operation(summary = "Rechercher des signalements",
            description = "Filtres optionnels. near=« lat,lng » trie par distance dans un rayon de radiusKm.")
    @GetMapping
    public List<ReportResponse> search(
            @RequestParam(required = false) ReportStatus status,
            @RequestParam(required = false) Category category,
            @Parameter(example = "36.8065,10.1815") @RequestParam(required = false) String near,
            @RequestParam(defaultValue = "2") @Min(0) @Max(50) double radiusKm,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return reports.search(status, category, near, radiusKm, page, size).stream().map(ReportResponse::from).toList();
    }

    @Operation(summary = "Mes signalements")
    @ApiResponse(responseCode = "200", description = "Liste")
    @ApiResponse(responseCode = "401", description = "En-tête X-User-Id absent")
    @GetMapping("/me")
    public List<ReportResponse> mine(@RequestHeader(value = USER_HEADER, required = false) String userId) {
        if (userId == null || userId.isBlank()) {
            throw new UnauthorizedException("En-tête " + USER_HEADER + " requis.");
        }
        return reports.findMine(userId).stream().map(ReportResponse::from).toList();
    }

    @Operation(summary = "Changer le statut",
            description = "SUBMITTED → CLASSIFIED → IN_PROGRESS → RESOLVED ; REJECTED avant le début des travaux.")
    @ApiResponse(responseCode = "200", description = "Statut changé")
    @ApiResponse(responseCode = "404", description = "Introuvable")
    @ApiResponse(responseCode = "409", description = "Transition interdite")
    @PatchMapping("/{id}/status")
    public ReportResponse changeStatus(@PathVariable String id, @Valid @RequestBody UpdateStatusRequest request,
                                       @RequestHeader(value = USER_HEADER, required = false) String userId) {
        return ReportResponse.from(reports.changeStatus(id, request, userId == null ? "anonymous" : userId));
    }

    @Operation(summary = "Supprimer un signalement",
            description = "L'auteur tant que le statut est SUBMITTED, ou un ADMIN.")
    @ApiResponse(responseCode = "204", description = "Supprimé")
    @ApiResponse(responseCode = "403", description = "Ni l'auteur ni un administrateur")
    @ApiResponse(responseCode = "404", description = "Introuvable")
    @ApiResponse(responseCode = "409", description = "Déjà pris en charge")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id,
                       @RequestHeader(value = USER_HEADER, required = false) String userId,
                       @RequestHeader(value = ROLES_HEADER, required = false) String roles) {
        boolean admin = roles != null && Arrays.stream(roles.split(","))
                .anyMatch(r -> r.trim().equalsIgnoreCase("ADMIN"));
        reports.delete(id, userId, admin);
    }
}
