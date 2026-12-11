package tn.esprit.cityfix.sla.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.cityfix.sla.dto.PolicyDtos.PolicyResponse;
import tn.esprit.cityfix.sla.dto.PolicyDtos.UpdatePolicyRequest;
import tn.esprit.cityfix.sla.dto.TrackerDtos.CheckReport;
import tn.esprit.cityfix.sla.dto.TrackerDtos.StartTrackingRequest;
import tn.esprit.cityfix.sla.dto.TrackerDtos.TrackerResponse;
import tn.esprit.cityfix.sla.entity.SlaStatus;
import tn.esprit.cityfix.sla.service.SlaPolicyService;
import tn.esprit.cityfix.sla.service.SlaTrackerService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/sla")
@Tag(name = "SLA", description = "Politiques de délai, suivi des échéances et escalade des retards")
public class SlaController {

    private final SlaPolicyService policyService;
    private final SlaTrackerService trackerService;

    public SlaController(SlaPolicyService policyService, SlaTrackerService trackerService) {
        this.policyService = policyService;
        this.trackerService = trackerService;
    }

    // ----------------------------------------------------------------- politiques

    @GetMapping("/policies")
    @Operation(summary = "Lister les politiques SLA", description = "Filtre optionnel par catégorie.")
    @ApiResponse(responseCode = "200", description = "Politiques (catégorie, priorité, délai, seuil d'alerte)")
    public List<PolicyResponse> policies(
            @Parameter(description = "ROADS, LIGHTING, WASTE, WATER ou GREEN") @RequestParam(required = false)
            String category) {
        return policyService.findAll(category);
    }

    @PatchMapping("/policies/{category}")
    @Operation(summary = "Modifier le délai d'une politique",
            description = "La catégorie est dans l'URI, la priorité et le nouveau délai dans le corps.")
    @ApiResponse(responseCode = "200", description = "Politique modifiée")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Catégorie ou politique inconnue",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public PolicyResponse updatePolicy(@Parameter(example = "ROADS") @PathVariable String category,
                                       @Valid @RequestBody UpdatePolicyRequest request) {
        return policyService.update(category, request);
    }

    // ----------------------------------------------------------------- suivis

    @PostMapping("/trackers")
    @Operation(summary = "Démarrer le suivi SLA d'un signalement",
            description = "Équivalent manuel de l'événement ReportClassified (tests, démo sans RabbitMQ).")
    @ApiResponse(responseCode = "201", description = "Suivi créé, échéance calculée")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Signalement déjà suivi",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<TrackerResponse> start(@Valid @RequestBody StartTrackingRequest request) {
        TrackerResponse created = trackerService.start(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{reportId}").buildAndExpand(created.reportId()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/trackers")
    @Operation(summary = "Lister les suivis", description = "Filtres optionnels ; les plus urgents d'abord.")
    @ApiResponse(responseCode = "200", description = "Suivis")
    public List<TrackerResponse> trackers(@RequestParam(required = false) SlaStatus status,
                                          @Parameter(description = "Code du département, ex. ROADS")
                                          @RequestParam(required = false) String dept) {
        return trackerService.search(status, dept);
    }

    @GetMapping("/trackers/{reportId}")
    @Operation(summary = "Suivi SLA d'un signalement")
    @ApiResponse(responseCode = "200", description = "Suivi trouvé (statut, échéance, minutes restantes)")
    @ApiResponse(responseCode = "404", description = "Aucun suivi pour ce signalement",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public TrackerResponse tracker(@PathVariable String reportId) {
        return trackerService.findByReportId(reportId);
    }

    @GetMapping("/breaches")
    @Operation(summary = "Retards en cours", description = "Suivis BREACHED non résolus, pour le tableau de bord admin.")
    @ApiResponse(responseCode = "200", description = "Retards")
    public List<TrackerResponse> breaches(@Parameter(description = "Code du département, ex. ROADS")
                                          @RequestParam(required = false) String dept) {
        return trackerService.breaches(dept);
    }

    @PatchMapping("/trackers/{id}/escalate")
    @Operation(summary = "Escalader manuellement un suivi", description = "Monte le niveau d'escalade et publie SlaBreached.")
    @ApiResponse(responseCode = "200", description = "Suivi escaladé")
    @ApiResponse(responseCode = "404", description = "Suivi introuvable",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Suivi déjà clos (MET ou résolu)",
            content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    public TrackerResponse escalate(@PathVariable Long id) {
        return trackerService.escalate(id);
    }

    @PostMapping("/check")
    @Operation(summary = "Lancer le contrôle des échéances maintenant",
            description = "Même traitement que le contrôle planifié (toutes les 5 minutes).")
    @ApiResponse(responseCode = "200", description = "Nombre de suivis passés AT_RISK, BREACHED, relancés, escaladés")
    public CheckReport check() {
        return trackerService.checkDeadlines();
    }
}
