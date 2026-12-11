package tn.esprit.cityfix.sla.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.cityfix.sla.dto.AlertDtos.AlertResponse;
import tn.esprit.cityfix.sla.exception.ApiException;
import tn.esprit.cityfix.sla.service.AlertService;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
@Tag(name = "Alertes", description = "Alertes de retard : cloche de l'application et e-mails")
public class AlertController {

    /** En-tête ajouté par l'API Gateway après vérification du JWT Keycloak. */
    static final String USER_HEADER = "X-User-Id";

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @GetMapping("/me")
    @Operation(summary = "Mes alertes (cloche)",
            description = "L'utilisateur est identifié par l'en-tête X-User-Id transmis par la Gateway.")
    @ApiResponse(responseCode = "200", description = "Alertes de l'utilisateur, les plus récentes d'abord")
    @ApiResponse(responseCode = "401", description = "Utilisateur non identifié",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<AlertResponse> mine(@Parameter(description = "Id de l'utilisateur (posé par la Gateway)")
                                    @RequestHeader(value = USER_HEADER, required = false) String userId) {
        if (userId == null || userId.isBlank()) {
            throw ApiException.unauthorized("Utilisateur non identifié : en-tête " + USER_HEADER + " absent");
        }
        return alertService.forRecipient(userId);
    }

    @GetMapping
    @Operation(summary = "Alertes d'un destinataire ou d'un signalement",
            description = "recipientId : id utilisateur, « department:ROADS » ou « admin » ; ou bien reportId.")
    @ApiResponse(responseCode = "200", description = "Alertes")
    @ApiResponse(responseCode = "400", description = "Ni recipientId ni reportId",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public List<AlertResponse> search(@RequestParam(required = false) String recipientId,
                                      @RequestParam(required = false) String reportId) {
        if (recipientId != null && !recipientId.isBlank()) {
            return alertService.forRecipient(recipientId);
        }
        if (reportId != null && !reportId.isBlank()) {
            return alertService.forReport(reportId);
        }
        throw ApiException.badRequest("Précisez recipientId ou reportId");
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Marquer une alerte comme lue")
    @ApiResponse(responseCode = "200", description = "Alerte marquée lue")
    @ApiResponse(responseCode = "404", description = "Alerte introuvable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public AlertResponse markRead(@PathVariable Long id) {
        return alertService.markRead(id);
    }
}
