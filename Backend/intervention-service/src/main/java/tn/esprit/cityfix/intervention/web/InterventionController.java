package tn.esprit.cityfix.intervention.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.cityfix.intervention.client.ReportClient;
import tn.esprit.cityfix.intervention.client.ReportDto;
import tn.esprit.cityfix.intervention.client.ReportNotFoundException;
import tn.esprit.cityfix.intervention.client.ReportServiceUnavailableException;

import java.util.Map;

/**
 * Démonstration de l'appel synchrone. Oussema l'utilisera dans POST /api/interventions
 * pour récupérer la position et la description du signalement avant de planifier.
 */
@RestController
@RequestMapping("/api/interventions")
@RequiredArgsConstructor
@Tag(name = "Interventions", description = "Appel synchrone vers Signalement (OpenFeign + Resilience4j)")
public class InterventionController {

    private final ReportClient reports;

    @Operation(summary = "Préparer une intervention",
            description = "Récupère le signalement auprès de report-service (OpenFeign, via API Gateway) "
                    + "et indique s'il peut être planifié.")
    @ApiResponse(responseCode = "200", description = "Signalement récupéré")
    @ApiResponse(responseCode = "404", description = "Signalement inconnu")
    @ApiResponse(responseCode = "503", description = "Signalement injoignable : fallback du circuit breaker")
    @GetMapping("/plan/{reportId}")
    public Map<String, Object> plan(@PathVariable String reportId,
                                    @RequestHeader("Authorization") String authorization) {
        ReportDto r = reports.getReport(reportId, authorization);
        boolean plannable = !"RESOLVED".equals(r.status()) && !"REJECTED".equals(r.status());
        return Map.of(
                "reportId", r.id(),
                "title", r.title(),
                "reportStatus", r.status(),
                "departmentCode", r.departmentCode() == null ? "UNKNOWN" : r.departmentCode(),
                "location", r.latitude() + "," + r.longitude(),
                "plannable", plannable,
                "source", "report-service via OpenFeign et API Gateway");
    }

    @ExceptionHandler(ReportNotFoundException.class)
    ProblemDetail notFound(ReportNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(ReportServiceUnavailableException.class)
    ProblemDetail unavailable(ReportServiceUnavailableException e) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, e.getMessage());
        pd.setTitle("Fallback du circuit breaker");
        return pd;
    }
}
